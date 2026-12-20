package com.example.engine3d

import com.example.audio.SoundEngine
import com.example.data.AiDifficultyTier
import com.example.data.CarBodyStyle
import com.example.data.CarCustomization
import com.example.data.CarSpec
import com.example.data.CarUpgrades
import com.example.data.CareerStage
import com.example.data.GameCatalog
import com.example.data.GraphicsQuality
import com.example.data.HudSnapshot
import com.example.data.MinimapRacerDot
import com.example.data.PaintColor
import com.example.data.RacePhase
import com.example.data.RaceResult
import com.example.data.RacerTelemetry
import com.example.data.StoryChapter
import com.example.data.StoryChoiceOption
import com.example.data.StoryObjectiveType
import com.example.data.TrackSpec
import com.example.data.TrackTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class RacerState(
    val id: Int,
    val isPlayer: Boolean,
    var carStyle: CarBodyStyle,
    var carId: String = "strada_gt",
    var paintR: Float,
    var paintG: Float,
    var paintB: Float,
    var splineDist: Float,
    var lateral: Float,
    var lateralVel: Float = 0f,
    var speed: Float = 0f,
    var steerVisual: Float = 0f,
    var slipAngle: Float = 0f,
    var bodyRoll: Float = 0f,
    var bodyPitch: Float = 0f,
    var wheelSpin: Float = 0f,
    var nitro: Float = 0.65f,
    var nitroActive: Boolean = false,
    var drifting: Boolean = false,
    var braking: Boolean = false,
    var boostTimer: Float = 0f,
    var lap: Int = 1,
    var maxCheckpoint: Int = 0,
    var totalProgress: Float = 0f,
    var finished: Boolean = false,
    var finishTimeMs: Long = 0L,
    var lapStartMs: Long = 0L,
    var bestLapMs: Long = 0L,
    var worldPos: Vec3 = Vec3(0f, 0f, 0f),
    var forward: Vec3 = Vec3(0f, 0f, -1f),
    var right: Vec3 = Vec3(1f, 0f, 0f),
    var up: Vec3 = Vec3(0f, 1f, 0f),
    var yawRad: Float = 0f,
    var aiTargetLane: Float = 0f,
    var aiLaneTimer: Float = 0f,
    var aiSkill: Float = 0.92f
)

class Particle(
    var active: Boolean = false,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var life: Float = 0f, var maxLife: Float = 0.5f,
    var size: Float = 0.4f,
    var r: Float = 1f, var g: Float = 1f, var b: Float = 1f
)

class SkidMark(
    var active: Boolean = false,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var yawDeg: Float = 0f,
    var life: Float = 0f, var maxLife: Float = 7f
)

class RaceInput {
    @Volatile var steerLeft: Boolean = false
    @Volatile var steerRight: Boolean = false
    @Volatile var tiltSteer: Float = 0f
    @Volatile var brakeDrift: Boolean = false
    @Volatile var throttlePressed: Boolean = false
    @Volatile var reversePressed: Boolean = false
    @Volatile var nitroPressed: Boolean = false
    @Volatile var useTilt: Boolean = false
}

class RaceEngine(
    private val soundEngine: SoundEngine,
    private val onRaceFinished: (RaceResult) -> Unit
) {
    val input = RaceInput()

    @Volatile var phase: RacePhase = RacePhase.MENU_ORBIT
        private set
    @Volatile var trackSpec: TrackSpec = GameCatalog.tracks.first()
        private set
    @Volatile var playerCar: CarSpec = GameCatalog.cars.first()
        private set
    @Volatile var playerPaint: PaintColor = GameCatalog.paints.first()
        private set
    @Volatile var playerCustomization: CarCustomization = CarCustomization()
        private set
    @Volatile var playerUpgrades: CarUpgrades = CarUpgrades()
        private set
    @Volatile var activeCareerStage: CareerStage? = null
        private set
    @Volatile var activeStoryChapter: StoryChapter? = null
        private set
    @Volatile var activeStoryChoice: StoryChoiceOption? = null
        private set
    @Volatile var activeAiTier: AiDifficultyTier = AiDifficultyTier.AMATEUR
        private set
    @Volatile var activeLaps: Int = trackSpec.laps
        private set
    @Volatile var isOnlineRace: Boolean = false
        private set
    @Volatile var onlineOpponentName: String? = null
        private set
    @Volatile var onlineIsHost: Boolean = true
        private set
    // 0 = Terceira Pessoa (principal), 1 = Cinema (câmeras alinhadas ao mapa)
    @Volatile var cameraMode: Int = 0
        private set
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    val freeRoamCameraMode: Int
        get() = cameraMode

    @Volatile var garageYawOffset: Float = 0.58f
    @Volatile var garagePitch: Float = 0.24f
    @Volatile var garageDragVel: Float = 0f

    var world: TrackWorld = TrackWorld(trackSpec)
        private set
    var cityWorld: CityFreeRoamWorld? = null
        private set

    val racers: MutableList<RacerState> = mutableListOf()
    val particles: Array<Particle> = Array(180) { Particle() }
    val skidMarks: Array<SkidMark> = Array(110) { SkidMark() }
    private var nextParticleIdx = 0
    private var nextSkidIdx = 0
    private var skidAccum = 0f

    // Drift combo system
    private var driftCharge = 0f
    private var driftChainPoints = 0
    private var driftSessionPoints = 0
    private var driftCombo = 1
    private var wasDrifting = false
    private var driftHoldTimer = 0f

    // Remote online interpolation target
    @Volatile private var remoteTarget: RacerTelemetry? = null

    // Free roam state
    private var freeX = 0f; private var freeY = 0f; private var freeZ = 140f
    private var freeYaw = 0f; private var freeVelY = 0f
    private var beaconsCollected = 0
    private var bestTrapKmh = 0; private var lastTrapKmh = 0
    private var trapCooldown = 0f

    var elapsedTimeSec: Float = 0f
        private set
    var raceTimeMs: Long = 0L
        private set
    var countdownTimer: Float = 3.2f
        private set
    var lastCountdownInt: Int = 4
        private set
    var coinSpinAngle: Float = 0f
        private set
    var coinsThisRace: Int = 0
        private set
    var calloutText: String? = null
        private set
    private var calloutTimer: Float = 0f
    private var coinRespawnTimer: Float = 0f
    var cameraShake: Float = 0f
        private set
    private var finishReported = false
    private val rng = Random(1234)
    private var hudAccumSec = 0f
    var lastHudSnapshot: HudSnapshot = HudSnapshot()
        private set

    init {
        rebuildGrid(RacePhase.MENU_ORBIT)
    }

    @Synchronized
    fun configureSelection(
        track: TrackSpec,
        car: CarSpec,
        paint: PaintColor,
        customization: CarCustomization = playerCustomization,
        upgrades: CarUpgrades = playerUpgrades
    ) {
        val trackChanged = track.id != trackSpec.id
        trackSpec = track
        playerCar = car
        playerPaint = paint
        playerCustomization = customization
        playerUpgrades = upgrades
        if (trackChanged && phase != RacePhase.FREE_ROAM) {
            world = TrackWorld(trackSpec)
            rebuildGrid(phase)
        } else {
            racers.firstOrNull { it.isPlayer }?.let { p ->
                p.carStyle = car.style
                p.carId = car.id
                p.paintR = paint.r; p.paintG = paint.g; p.paintB = paint.b
            }
        }
    }

    @Synchronized
    fun updateCustomization(custom: CarCustomization) {
        playerCustomization = custom
    }

    @Synchronized
    fun updateUpgrades(upgrades: CarUpgrades) {
        playerUpgrades = upgrades
    }

    @Synchronized
    fun setMode(newPhase: RacePhase) {
        phase = newPhase
        if (newPhase == RacePhase.MENU_ORBIT || newPhase == RacePhase.GARAGE_ORBIT) {
            soundEngine.updateTelemetry(0f, active = false, isDrifting = false, isNitro = false)
            if (newPhase == RacePhase.GARAGE_ORBIT) {
                garageYawOffset = 0.62f; garagePitch = 0.24f; garageDragVel = 0f
            }
            if (racers.isEmpty()) rebuildGrid(newPhase)
            racers.firstOrNull { it.isPlayer }?.let { player ->
                player.speed = 0f; player.nitroActive = false; player.drifting = false
                player.braking = false; player.steerVisual = 0f
                player.splineDist = world.spline.totalLength - 14f
                player.lateral = 0f
                syncRacerWorld(player)
            }
        } else if (newPhase == RacePhase.PAUSED) {
            soundEngine.updateTelemetry(0f, active = false, isDrifting = false, isNitro = false)
        }
    }

    @Synchronized
    fun startRace() {
        isOnlineRace = false; onlineOpponentName = null; remoteTarget = null
        activeCareerStage = null; activeStoryChapter = null; activeStoryChoice = null
        activeAiTier = AiDifficultyTier.AMATEUR
        activeLaps = trackSpec.laps
        resetAndStartRace()
    }

    @Synchronized
    fun startCareerStage(stage: CareerStage) {
        isOnlineRace = false; onlineOpponentName = null; remoteTarget = null
        activeStoryChapter = null; activeStoryChoice = null
        val stageTrack = GameCatalog.trackById(stage.trackId)
        if (stageTrack.id != trackSpec.id) { trackSpec = stageTrack; world = TrackWorld(trackSpec) }
        activeCareerStage = stage; activeAiTier = stage.aiTier; activeLaps = stage.laps
        resetAndStartRace()
    }

    @Synchronized
    fun startStoryChapter(chapter: StoryChapter, choice: StoryChoiceOption?) {
        isOnlineRace = false; onlineOpponentName = null; remoteTarget = null
        activeCareerStage = null
        val chTrack = GameCatalog.trackById(chapter.trackId)
        if (chTrack.id != trackSpec.id) { trackSpec = chTrack; world = TrackWorld(trackSpec) }
        activeStoryChapter = chapter; activeStoryChoice = choice
        activeAiTier = chapter.aiTier; activeLaps = chapter.laps
        resetAndStartRace()
        if (choice != null && choice.nitroStartBonus > 0f) {
            racers.firstOrNull { it.isPlayer }?.let {
                it.nitro = min(1f, it.nitro + choice.nitroStartBonus)
            }
        }
    }

    @Synchronized
    fun startOnlineRace(
        track: TrackSpec,
        laps: Int,
        isHost: Boolean,
        opponentName: String,
        opponentCarId: String,
        opponentPaintId: String
    ) {
        activeCareerStage = null; activeStoryChapter = null; activeStoryChoice = null
        isOnlineRace = true
        onlineIsHost = isHost
        onlineOpponentName = opponentName
        remoteTarget = null
        if (track.id != trackSpec.id) { trackSpec = track; world = TrackWorld(trackSpec) }
        activeLaps = laps.coerceIn(1, 5)
        resetAndStartOnlineGrid(opponentCarId, opponentPaintId)
    }

    @Synchronized
    fun applyRemoteTelemetry(t: RacerTelemetry) {
        remoteTarget = t
    }

    @Synchronized
    fun buildPlayerTelemetry(uid: String, displayName: String, ready: Boolean): RacerTelemetry {
        val p = racers.firstOrNull { it.isPlayer } ?: return RacerTelemetry(uid = uid, displayName = displayName, ready = ready)
        return RacerTelemetry(
            uid = uid, displayName = displayName,
            carId = playerCar.id, paintId = playerPaint.id,
            splineDist = p.splineDist, lateral = p.lateral, speed = p.speed,
            slipAngle = p.slipAngle, bodyRoll = p.bodyRoll, lap = p.lap,
            totalProgress = p.totalProgress, nitroActive = p.nitroActive,
            drifting = p.drifting, finished = p.finished, finishTimeMs = p.finishTimeMs,
            ready = ready
        )
    }

    @Synchronized
    fun startFreeRoamCity() {
        isOnlineRace = false; onlineOpponentName = null; remoteTarget = null
        activeCareerStage = null; activeStoryChapter = null; activeStoryChoice = null
        val cw = cityWorld ?: CityFreeRoamWorld().also { cityWorld = it }
        cw.resetBeacons()
        beaconsCollected = 0; bestTrapKmh = 0; lastTrapKmh = 0; trapCooldown = 0f
        freeX = 0f; freeY = 0f; freeZ = 165f; freeYaw = 0f; freeVelY = 0f
        cameraMode = 0
        driftCharge = 0f; driftChainPoints = 0; driftSessionPoints = 0; driftCombo = 1; wasDrifting = false
        for (p in particles) p.active = false
        for (s in skidMarks) s.active = false
        racers.clear()
        val player = RacerState(
            id = 0, isPlayer = true, carStyle = playerCar.style, carId = playerCar.id,
            paintR = playerPaint.r, paintG = playerPaint.g, paintB = playerPaint.b,
            splineDist = 0f, lateral = 0f, speed = 0f,
            worldPos = Vec3(freeX, freeY, freeZ),
            forward = Vec3(0f, 0f, -1f), right = Vec3(1f, 0f, 0f), up = Vec3(0f, 1f, 0f), yawRad = 0f
        )
        racers.add(player)
        phase = RacePhase.FREE_ROAM
    }

    @Synchronized
    fun cycleCameraMode() {
        cameraMode = if (cameraMode == 0) 1 else 0
    }

    @Synchronized
    fun cycleFreeRoamCamera() {
        cycleCameraMode()
    }

    @Synchronized
    fun resetFreeRoamCar() {
        freeX = 0f; freeY = 0f; freeZ = 165f; freeYaw = 0f; freeVelY = 0f
        racers.firstOrNull { it.isPlayer }?.let {
            it.speed = 0f; it.slipAngle = 0f; it.lateralVel = 0f
            it.worldPos = Vec3(freeX, freeY, freeZ)
            it.forward = Vec3(0f, 0f, -1f); it.right = Vec3(1f, 0f, 0f); it.yawRad = 0f
        }
    }

    private fun resetAndStartRace() {
        world.resetCoins()
        coinsThisRace = 0; raceTimeMs = 0L; countdownTimer = 3.2f; lastCountdownInt = 4
        calloutText = null; calloutTimer = 0f; coinRespawnTimer = 0f; cameraShake = 0f
        driftCharge = 0f; driftChainPoints = 0; driftSessionPoints = 0; driftCombo = 1; wasDrifting = false; driftHoldTimer = 0f
        finishReported = false
        for (p in particles) p.active = false
        for (s in skidMarks) s.active = false
        rebuildGrid(RacePhase.COUNTDOWN)
    }

    private fun resetAndStartOnlineGrid(opponentCarId: String, opponentPaintId: String) {
        world.resetCoins()
        coinsThisRace = 0; raceTimeMs = 0L; countdownTimer = 3.2f; lastCountdownInt = 4
        calloutText = null; calloutTimer = 0f; coinRespawnTimer = 0f; cameraShake = 0f
        driftCharge = 0f; driftChainPoints = 0; driftSessionPoints = 0; driftCombo = 1; wasDrifting = false; driftHoldTimer = 0f
        finishReported = false
        for (p in particles) p.active = false
        for (s in skidMarks) s.active = false
        racers.clear()
        val len = world.spline.totalLength
        val oppCar = GameCatalog.carById(opponentCarId)
        val oppPaint = GameCatalog.paintById(opponentPaintId)
        val myLat = if (onlineIsHost) -3.4f else 3.4f
        val oppLat = -myLat
        val p = RacerState(0, true, playerCar.style, playerCar.id, playerPaint.r, playerPaint.g, playerPaint.b, len - 14f, myLat)
        val o = RacerState(1, false, oppCar.style, oppCar.id, oppPaint.r, oppPaint.g, oppPaint.b, len - 14f, oppLat)
        syncRacerWorld(p); syncRacerWorld(o)
        racers.add(p); racers.add(o)
        phase = RacePhase.COUNTDOWN
    }

    @Synchronized
    fun addGarageDrag(dxRad: Float, dyRad: Float) {
        garageYawOffset += dxRad
        garagePitch = (garagePitch + dyRad).coerceIn(0.08f, 0.62f)
        garageDragVel = dxRad * 16f
    }

    @Synchronized
    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        elapsedTimeSec += dt
        coinSpinAngle = (coinSpinAngle + dt * 190f) % 360f
        cameraShake = max(0f, cameraShake - dt * 2.8f)
        if (calloutTimer > 0f) { calloutTimer -= dt; if (calloutTimer <= 0f) calloutText = null }
        updateSkidMarks(dt)

        when (phase) {
            RacePhase.MENU_ORBIT -> {
                updateParticles(dt)
                racers.firstOrNull { it.isPlayer }?.let {
                    it.carStyle = playerCar.style
                    it.paintR = playerPaint.r; it.paintG = playerPaint.g; it.paintB = playerPaint.b
                    syncRacerWorld(it)
                }
            }
            RacePhase.GARAGE_ORBIT -> {
                garageYawOffset += garageDragVel * dt
                garageDragVel *= (1f - min(1f, dt * 6f))
                racers.firstOrNull { it.isPlayer }?.let {
                    it.carStyle = playerCar.style
                    it.paintR = playerPaint.r; it.paintG = playerPaint.g; it.paintB = playerPaint.b
                    syncRacerWorld(it)
                }
            }
            RacePhase.PAUSED -> Unit
            RacePhase.COUNTDOWN -> {
                countdownTimer -= dt
                val cInt = when {
                    countdownTimer > 2.2f -> 3
                    countdownTimer > 1.2f -> 2
                    countdownTimer > 0.2f -> 1
                    else -> 0
                }
                if (cInt != lastCountdownInt && cInt in 0..3) {
                    lastCountdownInt = cInt
                    soundEngine.playCountdownBeep(go = (cInt == 0))
                    if (cInt == 0) { phase = RacePhase.RACING; callout("VAI!", 0.9f) }
                }
                for (r in racers) syncRacerWorld(r)
                soundEngine.updateTelemetry(0.18f, active = true, isDrifting = false, isNitro = false)
            }
            RacePhase.RACING -> {
                raceTimeMs += (dt * 1000f).toLong()
                for (r in racers) {
                    if (r.isPlayer) updatePlayer(r, dt)
                    else if (isOnlineRace) updateOnlineRemote(r, dt)
                    else updateAi(r, dt)
                    syncRacerWorld(r)
                    updateLapAndCheckpoints(r)
                }
                if (!isOnlineRace) resolveCarCollisions()
                updateParticles(dt)
                racers.firstOrNull { it.isPlayer }?.let { p ->
                    val maxRef = playerCar.maxSpeed * playerUpgrades.engineSpeedMult
                    soundEngine.updateTelemetry(
                        speedRatio = p.speed / maxRef,
                        active = true,
                        isDrifting = p.drifting && p.speed > 10f,
                        isNitro = p.nitroActive,
                        driftPower = if (p.drifting) (0.55f + driftCharge * 0.45f) else 0f
                    )
                }
            }
            RacePhase.FREE_ROAM -> {
                racers.firstOrNull { it.isPlayer }?.let { updateFreeRoamPlayer(it, dt) }
                updateParticles(dt)
                racers.firstOrNull { it.isPlayer }?.let { p ->
                    val maxRef = playerCar.maxSpeed * playerUpgrades.engineSpeedMult
                    soundEngine.updateTelemetry(
                        speedRatio = abs(p.speed) / maxRef,
                        active = true,
                        isDrifting = p.drifting && abs(p.speed) > 9f,
                        isNitro = p.nitroActive,
                        driftPower = if (p.drifting) 0.85f else 0f
                    )
                }
            }
            RacePhase.FINISHED -> {
                for (r in racers) {
                    r.speed = max(0f, r.speed - dt * 16f)
                    r.splineDist = (r.splineDist + r.speed * dt) % world.spline.totalLength
                    r.wheelSpin += r.speed * dt * 2.2f
                    r.nitroActive = false; r.drifting = false
                    syncRacerWorld(r)
                }
                updateParticles(dt)
                soundEngine.updateTelemetry(0f, active = false, isDrifting = false, isNitro = false)
            }
        }

        hudAccumSec += dt
        if (hudAccumSec >= 0.045f) {
            hudAccumSec = 0f
            lastHudSnapshot = buildHudSnapshot()
        }
    }

    private fun updatePlayer(r: RacerState, dt: Float) {
        val halfRoad = trackSpec.roadWidth * 0.5f
        val maxLat = halfRoad + 0.45f
        val steerInput = if (input.useTilt) input.tiltSteer.coerceIn(-1f, 1f)
        else (if (input.steerRight) 1f else 0f) - (if (input.steerLeft) 1f else 0f)

        val wantThrottle = input.throttlePressed
        val wantBrake = input.brakeDrift
        val canNitro = input.nitroPressed && r.nitro > 0.06f && r.speed > 5f
        r.nitroActive = canNitro
        r.braking = wantBrake
        val isNowDrifting = wantBrake && abs(steerInput) > 0.15f && r.speed > 14f
        r.drifting = isNowDrifting
        if (r.boostTimer > 0f) r.boostTimer -= dt

        // Drift combo & mini-turbo release boost
        if (isNowDrifting) {
            driftHoldTimer += dt
            driftCharge = min(1f, driftCharge + dt * 0.55f)
            val mult = activeStoryChoice?.driftBonusMult ?: 1f
            driftCombo = when {
                driftHoldTimer > 2.2f -> 3
                driftHoldTimer > 1.0f -> 2
                else -> 1
            }
            val pts = (dt * r.speed * 2.8f * driftCombo * mult).toInt().coerceAtLeast(1)
            driftChainPoints += pts
            driftSessionPoints += pts
            r.nitro = min(1f, r.nitro + dt * 0.25f * playerUpgrades.dustNitroGainMult)
            skidAccum += dt
            if (skidAccum >= 0.032f) {
                skidAccum = 0f
                spawnTireSkids(r)
            }
            if (rng.nextFloat() < 0.85f) spawnDriftSmoke(r)
            if (playerUpgrades.dustLevel > 0 && rng.nextFloat() < 0.45f) spawnDustPlume(r)
        } else if (wasDrifting) {
            if (driftCharge > 0.35f) {
                val boostDur = 0.55f + driftCharge * 0.9f
                r.boostTimer = max(r.boostTimer, boostDur)
                cameraShake = max(cameraShake, 0.26f)
                soundEngine.playDriftTurbo()
                callout("DRIFT TURBO! +$driftChainPoints", 0.95f)
            }
            driftCharge = 0f; driftHoldTimer = 0f; driftChainPoints = 0; driftCombo = 1
        }
        wasDrifting = isNowDrifting

        // Nitro consumption & passive regen
        if (r.nitroActive) {
            r.nitro = max(0f, r.nitro - dt * 0.34f)
            cameraShake = max(cameraShake, 0.22f)
            val fc = GameCatalog.nitroFlameById(playerCustomization.nitroFlameId)
            spawnExhaustTrail(r, fc.r, fc.g, fc.b, 2)
        } else if (!isNowDrifting) {
            r.nitro = min(1f, r.nitro + dt * 0.028f)
        }

        val isSandyTrack = trackSpec.theme == TrackTheme.DESERT_OASIS ||
            trackSpec.theme == TrackTheme.CANYON_SUNSET ||
            trackSpec.theme == TrackTheme.ALPINE_SNOW
        val onShoulder = abs(r.lateral) > halfRoad - (if (isSandyTrack) 1.15f else 0.6f)
        if (onShoulder && r.speed > 12f && rng.nextFloat() < 0.72f) {
            spawnDustPlume(r)
        }
        val curbSlow = if (onShoulder) playerUpgrades.sandDragFactor else 1.0f
        val effectiveMaxSpeed = playerCar.maxSpeed * playerUpgrades.engineSpeedMult
        val effectiveAccel = playerCar.acceleration * playerUpgrades.engineAccelMult
        val effectiveNitroPower = playerCar.nitroPower + playerUpgrades.turboPowerBonus
        val effectiveHandling = playerCar.handling * playerUpgrades.tireHandlingMult
        val brakeDecel = 44f + playerUpgrades.brakeDecelBonus

        val boostMult = when {
            r.boostTimer > 0f -> 1.46f
            r.nitroActive -> effectiveNitroPower
            else -> 1.0f
        }
        val targetMax = effectiveMaxSpeed * boostMult * curbSlow
        val accelRate = effectiveAccel * (if (r.nitroActive || r.boostTimer > 0f) 1.75f else 1.0f)

        when {
            r.nitroActive || r.boostTimer > 0f -> r.speed = min(targetMax, r.speed + accelRate * dt)
            wantBrake && !isNowDrifting -> r.speed = max(0f, r.speed - brakeDecel * dt)
            isNowDrifting -> r.speed = lerpFloat(r.speed, targetMax * (if (wantThrottle) 0.92f else 0.78f), dt * 2.0f)
            wantThrottle -> if (r.speed < targetMax) r.speed = min(targetMax, r.speed + accelRate * dt) else r.speed = max(targetMax, r.speed - 28f * dt)
            else -> r.speed = max(0f, r.speed - 14f * dt) // Natural coast when ACELERAR released
        }

        val speedFactor = (0.35f + (r.speed / effectiveMaxSpeed) * 0.65f).coerceIn(0.35f, 1.18f)
        val driftTurnBoost = if (isNowDrifting) 1.62f else 1.0f
        val sample = world.spline.sampleAtDistance(r.splineDist)
        val centrifugal = -sample.curvature * (r.speed * r.speed) * 0.011f
        val targetLatVel = steerInput * 20.5f * effectiveHandling * speedFactor * driftTurnBoost + centrifugal
        val grip = if (isNowDrifting) 3.8f + playerUpgrades.tireGripBonus * 0.35f else 9.2f + playerUpgrades.tireGripBonus
        r.lateralVel = lerpFloat(r.lateralVel, targetLatVel, min(1f, dt * grip))
        r.lateral += r.lateralVel * dt

        if (abs(r.lateral) > maxLat) {
            val sign = if (r.lateral > 0f) 1f else -1f
            r.lateral = sign * maxLat
            if (abs(r.lateralVel) > 3.5f) { cameraShake = max(cameraShake, 0.35f); soundEngine.playCrash(); spawnSparks(r, sign) }
            r.lateralVel = -r.lateralVel * 0.35f
            r.speed *= 0.90f
        }

        r.steerVisual = lerpFloat(r.steerVisual, steerInput * 0.48f, min(1f, dt * 12f))
        r.slipAngle = lerpFloat(r.slipAngle, if (isNowDrifting) -steerInput * 0.38f else -steerInput * 0.05f, min(1f, dt * 8f))
        r.bodyRoll = lerpFloat(r.bodyRoll, -steerInput * (if (isNowDrifting) 0.16f else 0.08f), min(1f, dt * 9f))
        r.bodyPitch = lerpFloat(r.bodyPitch, when { r.nitroActive || r.boostTimer > 0f -> -0.055f; wantBrake && !isNowDrifting -> 0.05f; else -> 0f }, min(1f, dt * 8f))

        r.splineDist = (r.splineDist + r.speed * dt) % world.spline.totalLength
        r.wheelSpin += r.speed * dt * 2.25f
    }

    private fun updateOnlineRemote(r: RacerState, dt: Float) {
        val target = remoteTarget ?: return
        val len = world.spline.totalLength
        val delta = wrappedDistDelta(target.splineDist, r.splineDist, len)
        r.splineDist = (r.splineDist + delta * min(1f, dt * 8f) + len) % len
        r.lateral = lerpFloat(r.lateral, target.lateral, min(1f, dt * 8f))
        r.speed = lerpFloat(r.speed, target.speed, min(1f, dt * 8f))
        r.slipAngle = lerpFloat(r.slipAngle, target.slipAngle, min(1f, dt * 8f))
        r.bodyRoll = lerpFloat(r.bodyRoll, target.bodyRoll, min(1f, dt * 8f))
        r.lap = target.lap
        r.totalProgress = target.totalProgress
        r.nitroActive = target.nitroActive
        r.drifting = target.drifting
        r.finished = target.finished
        r.finishTimeMs = target.finishTimeMs
        r.wheelSpin += r.speed * dt * 2.2f
    }

    private fun updateFreeRoamPlayer(r: RacerState, dt: Float) {
        val cw = cityWorld ?: return
        val steerInput = if (input.useTilt) input.tiltSteer.coerceIn(-1f, 1f)
        else (if (input.steerRight) 1f else 0f) - (if (input.steerLeft) 1f else 0f)
        val wantThrottle = input.throttlePressed
        val wantReverse = input.reversePressed
        val wantDrift = input.brakeDrift
        val canNitro = input.nitroPressed && r.nitro > 0.05f && r.speed > 4f
        r.nitroActive = canNitro
        r.braking = wantReverse || wantDrift
        r.drifting = wantDrift && abs(steerInput) > 0.15f && abs(r.speed) > 10f

        if (r.nitroActive) {
            r.nitro = max(0f, r.nitro - dt * 0.28f)
            val fc = GameCatalog.nitroFlameById(playerCustomization.nitroFlameId)
            spawnExhaustTrail(r, fc.r, fc.g, fc.b, 2)
        } else {
            r.nitro = min(1f, r.nitro + dt * (if (r.drifting) 0.24f * playerUpgrades.dustNitroGainMult else 0.08f))
        }

        val effectiveMaxSpeed = playerCar.maxSpeed * playerUpgrades.engineSpeedMult
        val effectiveAccel = playerCar.acceleration * playerUpgrades.engineAccelMult
        val effectiveNitroPower = playerCar.nitroPower + playerUpgrades.turboPowerBonus
        val effectiveHandling = playerCar.handling * playerUpgrades.tireHandlingMult
        val maxFwd = effectiveMaxSpeed * (if (r.nitroActive) effectiveNitroPower else 1f)
        val brakeDecel = 38f + playerUpgrades.brakeDecelBonus
        r.speed = when {
            r.nitroActive -> min(maxFwd, r.speed + effectiveAccel * 1.65f * dt)
            wantThrottle -> min(maxFwd, r.speed + effectiveAccel * dt)
            wantReverse -> max(-22f, r.speed - brakeDecel * dt)
            else -> if (r.speed > 0f) max(0f, r.speed - 14f * dt) else min(0f, r.speed + 18f * dt)
        }

        val speedDir = if (r.speed >= -0.5f) 1f else -1f
        val turnSpeed = (if (r.drifting) 2.55f else 1.85f) * effectiveHandling * (abs(r.speed) / 28f).coerceIn(0.25f, 1.0f)
        freeYaw -= steerInput * turnSpeed * speedDir * dt

        val fwdX = -sin(freeYaw)
        val fwdZ = -cos(freeYaw)
        val nextX = freeX + fwdX * r.speed * dt
        val nextZ = freeZ + fwdZ * r.speed * dt
        val bound = cw.worldHalf - 16f
        freeX = nextX.coerceIn(-bound, bound)
        freeZ = nextZ.coerceIn(-bound, bound)

        // Solid AABB building collision slide-out
        val carR = 1.65f
        for (col in cw.colliders) {
            if (freeX + carR > col.minX && freeX - carR < col.maxX && freeZ + carR > col.minZ && freeZ - carR < col.maxZ) {
                val dxL = abs((freeX + carR) - col.minX)
                val dxR = abs(col.maxX - (freeX - carR))
                val dzT = abs((freeZ + carR) - col.minZ)
                val dzB = abs(col.maxZ - (freeZ - carR))
                val m = minOf(dxL, dxR, dzT, dzB)
                when (m) {
                    dxL -> freeX = col.minX - carR
                    dxR -> freeX = col.maxX + carR
                    dzT -> freeZ = col.minZ - carR
                    else -> freeZ = col.maxZ + carR
                }
                if (abs(r.speed) > 12f) { soundEngine.playCrash(); cameraShake = max(cameraShake, 0.25f); r.speed *= 0.65f }
            }
        }

        // Stunt ramp height + gravity jump arc
        val groundH = cw.sampleRampHeight(freeX, freeZ)
        if (groundH > freeY + 0.05f) {
            freeVelY = max(freeVelY, (groundH - freeY) / dt * 0.72f)
            freeY = groundH
        } else if (freeY > groundH + 0.05f) {
            freeVelY -= 26f * dt
            freeY += freeVelY * dt
            if (freeY <= groundH) { freeY = groundH; freeVelY = 0f }
        } else {
            freeY = groundH; freeVelY = 0f
        }

        r.worldPos = Vec3(freeX, freeY, freeZ)
        r.forward = Vec3(fwdX, 0f, fwdZ)
        r.right = Vec3(cos(freeYaw), 0f, -sin(freeYaw))
        r.up = Vec3(0f, 1f, 0f)
        r.slipAngle = lerpFloat(r.slipAngle, if (r.drifting) -steerInput * 0.36f else -steerInput * 0.04f, min(1f, dt * 8f))
        r.yawRad = freeYaw + r.slipAngle
        r.steerVisual = lerpFloat(r.steerVisual, steerInput * 0.45f, min(1f, dt * 12f))
        r.bodyRoll = lerpFloat(r.bodyRoll, -steerInput * (if (r.drifting) 0.14f else 0.07f), min(1f, dt * 9f))
        r.wheelSpin += r.speed * dt * 2.25f

        if (r.drifting) {
            skidAccum += dt
            if (skidAccum >= 0.036f) { skidAccum = 0f; spawnTireSkids(r) }
            if (rng.nextFloat() < 0.85f) spawnDriftSmoke(r)
            if (playerUpgrades.dustLevel > 0 && rng.nextFloat() < 0.4f) spawnDustPlume(r)
        }

        // Collectible beacons
        for (b in cw.beacons) {
            if (b.collected) continue
            val dx = freeX - b.x; val dz = freeZ - b.z
            if (dx * dx + dz * dz < 25f) {
                b.collected = true; beaconsCollected++
                soundEngine.playCoin(); spawnCoinBurst(Vec3(b.x, 1.5f, b.z))
                callout("FAROL $beaconsCollected/${cw.beacons.size}!", 1.2f)
            }
        }

        // Speed-trap radars
        if (trapCooldown > 0f) trapCooldown -= dt
        else {
            val kmh = (abs(r.speed) * 3.85f).toInt()
            for (st in cw.speedTraps) {
                val dx = freeX - st.x; val dz = freeZ - st.z
                if (sqrt(dx * dx + dz * dz) < st.radius && kmh > 60) {
                    lastTrapKmh = kmh
                    if (kmh > bestTrapKmh) bestTrapKmh = kmh
                    trapCooldown = 3.0f
                    soundEngine.playBoost()
                    callout("RADAR: $kmh KM/H!", 1.3f)
                    break
                }
            }
        }
    }

    private fun updateAi(r: RacerState, dt: Float) {
        val len = world.spline.totalLength
        val player = racers.firstOrNull { it.isPlayer }
        val halfRoad = trackSpec.roadWidth * 0.5f - 1.45f

        val curSample = world.spline.sampleAtDistance((r.splineDist + 8f) % len)
        val aheadSample = world.spline.sampleAtDistance((r.splineDist + 24f) % len)
        val farSample = world.spline.sampleAtDistance((r.splineDist + 42f) % len)
        val curvNow = curSample.curvature
        val curvAhead = aheadSample.curvature
        val maxCurv = max(abs(curvNow), abs(curvAhead))

        // Racing line: hug inside apex on curves, shift smoothly on straights
        r.aiLaneTimer -= dt
        var desiredLane = when {
            abs(curvAhead) > 0.08f -> (if (curvAhead > 0f) -1f else 1f) * (halfRoad * 0.70f)
            abs(curvNow) > 0.08f -> (if (curvNow > 0f) -1f else 1f) * (halfRoad * 0.65f)
            else -> r.aiTargetLane
        }
        if (r.aiLaneTimer <= 0f) {
            r.aiLaneTimer = 1.1f + rng.nextFloat() * 1.6f
            if (maxCurv <= 0.08f) {
                r.aiTargetLane = (rng.nextFloat() * 2f - 1f) * (halfRoad * 0.55f)
            }
        }

        // Overtaking & slipstream drafting like a real player
        var drafting = false
        for (other in racers) {
            if (other.id == r.id) continue
            val aheadDist = wrappedDistDelta(other.splineDist, r.splineDist, len)
            val dl = other.lateral - r.lateral
            if (aheadDist in 2.5f..22f && abs(dl) < 2.2f) {
                drafting = true
            }
            if (aheadDist in 0.5f..24f && abs(dl) < 3.4f) {
                val passSide = when {
                    other.lateral > 1.2f -> other.lateral - 3.6f
                    other.lateral < -1.2f -> other.lateral + 3.6f
                    else -> if (r.id % 2 == 0) other.lateral + 3.6f else other.lateral - 3.6f
                }
                desiredLane = passSide.coerceIn(-halfRoad, halfRoad)
                break
            }
        }
        r.aiTargetLane = lerpFloat(r.aiTargetLane, desiredLane.coerceIn(-halfRoad, halfRoad), min(1f, dt * 4.5f))

        // Corner drifting & mini-turbo release
        val wasAiDrifting = r.drifting
        val shouldDrift = abs(curvNow) > 0.19f && r.speed > 26f
        r.drifting = shouldDrift
        if (shouldDrift) {
            r.nitro = min(1f, r.nitro + dt * 0.24f)
            if (rng.nextFloat() < 0.6f) {
                emitParticle(
                    r.worldPos.x - r.forward.x * 1.6f + r.right.x * (if (rng.nextBoolean()) -0.82f else 0.82f),
                    r.worldPos.y + 0.20f,
                    r.worldPos.z - r.forward.z * 1.6f + r.right.z * (if (rng.nextBoolean()) -0.82f else 0.82f),
                    (rng.nextFloat() - 0.5f) * 1.8f, 1.2f + rng.nextFloat(), (rng.nextFloat() - 0.5f) * 1.8f,
                    0.42f, 0.58f, 0.88f, 0.90f, 0.94f
                )
            }
        } else if (wasAiDrifting && r.speed > 24f) {
            r.boostTimer = max(r.boostTimer, 0.65f)
        }

        // Smart Nitro usage on straights or when chasing the player
        val progressDiff = if (player != null) player.totalProgress - r.totalProgress else 0f
        val isStraight = maxCurv < 0.09f && abs(farSample.curvature) < 0.12f
        val wantsNitro = r.speed > 22f && isStraight && (
            (progressDiff > 0.02f && r.nitro > 0.28f) ||
                r.nitro > 0.58f ||
                (r.nitroActive && r.nitro > 0.08f)
            )
        r.nitroActive = wantsNitro || r.boostTimer > 0f
        if (wantsNitro) {
            r.nitro = max(0f, r.nitro - dt * 0.32f)
            spawnExhaustTrail(r, r.paintR.coerceAtLeast(0.2f), r.paintG.coerceAtLeast(0.6f), 1.0f, 1)
        } else if (!shouldDrift) {
            r.nitro = min(1f, r.nitro + dt * 0.036f)
        }

        // Competitive pace scaled partially with player's engine upgrade so races stay thrilling
        val basePace = playerCar.maxSpeed * (1f + (playerUpgrades.engineSpeedMult - 1f) * 0.72f)
        val rubberBand = (progressDiff * activeAiTier.rubberBandGain).coerceIn(-0.05f, 0.18f)
        val cornerBrake = when {
            maxCurv > 0.26f -> activeAiTier.cornerBrakeFactor
            maxCurv > 0.16f -> lerpFloat(activeAiTier.cornerBrakeFactor, 1.0f, 0.45f)
            else -> 1.0f
        }
        val boostMult = when {
            r.boostTimer > 0f -> 1.32f
            wantsNitro -> 1.26f
            drafting -> 1.06f
            else -> 1.0f
        }
        val targetSpeed = basePace * (r.aiSkill + rubberBand) * cornerBrake * boostMult
        val rate = if (r.speed < targetSpeed) {
            if (r.nitroActive) 3.4f else 2.6f
        } else {
            4.2f
        }
        r.speed = lerpFloat(r.speed, targetSpeed, min(1f, dt * rate))
        r.braking = cornerBrake < 0.94f && r.speed > targetSpeed + 2.5f

        val steerErr = r.aiTargetLane - r.lateral
        val steerNorm = (steerErr * 0.24f).coerceIn(-1f, 1f)
        r.lateralVel = lerpFloat(r.lateralVel, steerNorm * 16.0f, min(1f, dt * 9.5f))
        r.lateral = (r.lateral + r.lateralVel * dt).coerceIn(-halfRoad, halfRoad)
        r.steerVisual = lerpFloat(r.steerVisual, steerNorm * 0.42f, min(1f, dt * 10f))
        r.slipAngle = lerpFloat(
            r.slipAngle,
            if (r.drifting) (if (curvNow > 0f) 0.28f else -0.28f) else -steerNorm * 0.04f,
            min(1f, dt * 8f)
        )
        r.bodyRoll = lerpFloat(r.bodyRoll, -steerNorm * (if (r.drifting) 0.14f else 0.08f), min(1f, dt * 8f))
        r.bodyPitch = lerpFloat(
            r.bodyPitch,
            when {
                r.nitroActive -> -0.05f
                r.braking -> 0.04f
                else -> 0f
            },
            min(1f, dt * 8f)
        )

        r.splineDist = (r.splineDist + r.speed * dt) % len
        r.wheelSpin += r.speed * dt * 2.25f
        if (r.boostTimer > 0f) r.boostTimer -= dt
    }

    private fun resolveCarCollisions() {
        val len = world.spline.totalLength
        for (i in racers.indices) {
            for (j in i + 1 until racers.size) {
                val a = racers[i]; val b = racers[j]
                val dd = wrappedDistDelta(a.splineDist, b.splineDist, len)
                val dl = a.lateral - b.lateral
                if (abs(dd) < 4.5f && abs(dl) < 2.2f) {
                    val push = if (dl >= 0f) 1f else -1f
                    val overlap = (2.2f - abs(dl)) * 0.52f
                    a.lateral += push * overlap; b.lateral -= push * overlap
                    a.lateralVel += push * 4.2f; b.lateralVel -= push * 4.2f
                    if (a.isPlayer || b.isPlayer) {
                        cameraShake = max(cameraShake, 0.25f)
                        soundEngine.playCrash(); spawnSparks(if (a.isPlayer) a else b, -push)
                    }
                }
            }
        }
    }

    private fun updateLapAndCheckpoints(r: RacerState) {
        if (r.finished) return
        val norm = r.splineDist / world.spline.totalLength
        val quarter = (norm * 4f).toInt().coerceIn(0, 3)
        if (quarter == r.maxCheckpoint + 1) r.maxCheckpoint = quarter
        if (r.maxCheckpoint >= 2 && quarter == 0) {
            val lapTime = raceTimeMs - r.lapStartMs
            if (lapTime > 4000L) {
                if (r.bestLapMs == 0L || lapTime < r.bestLapMs) r.bestLapMs = lapTime
                r.lapStartMs = raceTimeMs; r.maxCheckpoint = 0
                if (r.lap >= activeLaps) {
                    r.finished = true; r.finishTimeMs = raceTimeMs
                    if (r.isPlayer && !finishReported) {
                        finishReported = true
                        val pos = computeStanding(r)
                        val wonRace = pos == 1
                        val bonus = if (wonRace) 150 else 0
                        val driftBonus = if (wonRace) (driftSessionPoints / 25).coerceIn(0, 300) else 0
                        val storyMet = checkStoryObjective(pos, raceTimeMs, driftSessionPoints)
                        phase = RacePhase.FINISHED
                        soundEngine.playFanfare()
                        onRaceFinished(
                            RaceResult(
                                trackId = trackSpec.id, trackName = trackSpec.name,
                                position = pos, totalTimeMs = raceTimeMs,
                                bestLapMs = if (r.bestLapMs > 0L) r.bestLapMs else raceTimeMs,
                                coinsCollected = 0, positionBonus = bonus,
                                isNewRaceRecord = false, isNewLapRecord = false,
                                careerStageId = activeCareerStage?.id, careerStageTitle = activeCareerStage?.title,
                                isOnlineRace = isOnlineRace, onlineWon = isOnlineRace && pos == 1,
                                onlineOpponentName = onlineOpponentName,
                                driftPoints = driftSessionPoints, driftBonusCoins = driftBonus,
                                storyChapterId = activeStoryChapter?.id, storyChapterTitle = activeStoryChapter?.title,
                                storyObjectiveMet = storyMet
                            )
                        )
                    }
                } else {
                    r.lap++
                    if (r.isPlayer) callout(if (r.lap == activeLaps) "VOLTA FINAL!" else "VOLTA ${r.lap}/$activeLaps", 1.2f)
                }
            }
        }
        val effectiveNorm = if (r.lap == 1 && r.maxCheckpoint == 0 && norm > 0.85f) norm - 1f else norm
        r.totalProgress = (r.lap - 1) + effectiveNorm
    }

    private fun checkStoryObjective(pos: Int, totalMs: Long, driftPts: Int): Boolean {
        val ch = activeStoryChapter ?: return false
        return when (ch.objectiveType) {
            StoryObjectiveType.WIN_PODIUM -> pos <= 3
            StoryObjectiveType.DRIFT_TARGET -> driftPts >= ch.objectiveValue
            StoryObjectiveType.TIME_LIMIT -> totalMs <= ch.objectiveValue * 1000L
            StoryObjectiveType.WIN_FIRST, StoryObjectiveType.BOSS_DUEL -> pos == 1
        }
    }

    private fun syncRacerWorld(r: RacerState) {
        val s = world.spline.sampleAtDistance(r.splineDist)
        r.worldPos = Vec3(s.pos.x + s.right.x * r.lateral, s.pos.y + s.right.y * r.lateral, s.pos.z + s.right.z * r.lateral)
        r.forward = s.forward; r.right = s.right; r.up = s.up
        r.yawRad = atan2(-s.forward.x, -s.forward.z) + r.slipAngle
    }

    private fun rebuildGrid(newPhase: RacePhase) {
        phase = newPhase; racers.clear()
        val len = world.spline.totalLength
        val startOffsets = listOf(
            Triple(len - 18f, -3.4f, true), Triple(len - 18f, 3.4f, false),
            Triple(len - 10f, -3.4f, false), Triple(len - 10f, 3.4f, false)
        )
        val aiColors = activeStoryChapter?.rivalColors ?: activeCareerStage?.rivalColors ?: listOf(
            Triple(0.08f, 0.72f, 0.98f), Triple(0.98f, 0.78f, 0.14f), Triple(0.18f, 0.86f, 0.48f)
        )
        val aiStyles = listOf(CarBodyStyle.VORTEX_RS, CarBodyStyle.KITSUNE_DRIFT, CarBodyStyle.MUSCLE_V8)
        val aiCarIds = listOf("vortex_rs", "lancer_evo", "mustang_gt")
        var aiIdx = 0
        startOffsets.forEachIndexed { i, (dist, lat, isPlayer) ->
            val r = if (isPlayer) {
                RacerState(
                    i, true, playerCar.style, playerCar.id, playerPaint.r, playerPaint.g, playerPaint.b,
                    if (newPhase == RacePhase.MENU_ORBIT || newPhase == RacePhase.GARAGE_ORBIT) len - 14f else dist,
                    if (newPhase == RacePhase.MENU_ORBIT || newPhase == RacePhase.GARAGE_ORBIT) 0f else lat
                )
            } else {
                val c = aiColors[aiIdx]; val style = aiStyles[aiIdx]; val cid = aiCarIds[aiIdx]; val skill = activeAiTier.rivalSkills[aiIdx]
                aiIdx++
                RacerState(i, false, style, cid, c.first, c.second, c.third, dist, lat, aiTargetLane = lat, aiSkill = skill)
            }
            syncRacerWorld(r); racers.add(r)
        }
    }

    private fun computeStanding(target: RacerState): Int {
        var rank = 1
        for (other in racers) {
            if (other.id == target.id) continue
            if (other.finished && !target.finished) rank++
            else if (other.finished && target.finished && other.finishTimeMs < target.finishTimeMs) rank++
            else if (!other.finished && !target.finished && other.totalProgress > target.totalProgress) rank++
        }
        return rank
    }

    private fun wrappedDistDelta(a: Float, b: Float, length: Float): Float {
        var d = a - b
        if (d > length * 0.5f) d -= length
        if (d < -length * 0.5f) d += length
        return d
    }

    private fun callout(text: String, duration: Float) { calloutText = text; calloutTimer = duration }

    private fun emitParticle(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, life: Float, size: Float, r: Float, g: Float, b: Float) {
        val cap = graphicsQuality.maxParticles.coerceIn(1, particles.size)
        if (nextParticleIdx >= cap) nextParticleIdx = 0
        val p = particles[nextParticleIdx]
        nextParticleIdx = (nextParticleIdx + 1) % cap
        p.active = true; p.x = x; p.y = y; p.z = z; p.vx = vx; p.vy = vy; p.vz = vz
        p.life = life; p.maxLife = life; p.size = size; p.r = r; p.g = g; p.b = b
    }

    private fun spawnTireSkids(r: RacerState) {
        val cap = graphicsQuality.maxSkidMarks.coerceIn(0, skidMarks.size)
        if (cap == 0) return
        val yawDeg = Math.toDegrees(r.yawRad.toDouble()).toFloat()
        for (side in listOf(-0.82f, 0.82f)) {
            if (nextSkidIdx >= cap) nextSkidIdx = 0
            val s = skidMarks[nextSkidIdx]
            nextSkidIdx = (nextSkidIdx + 1) % cap
            s.active = true
            s.x = r.worldPos.x - r.forward.x * 1.4f + r.right.x * side
            s.y = r.worldPos.y + 0.022f
            s.z = r.worldPos.z - r.forward.z * 1.4f + r.right.z * side
            s.yawDeg = yawDeg
            s.life = 7.5f; s.maxLife = 7.5f
        }
    }

    private fun spawnDriftSmoke(r: RacerState) {
        val sm = GameCatalog.smokeById(playerCustomization.smokeId)
        for (side in listOf(-0.85f, 0.85f)) {
            emitParticle(
                r.worldPos.x - r.forward.x * 1.6f + r.right.x * side,
                r.worldPos.y + 0.20f,
                r.worldPos.z - r.forward.z * 1.6f + r.right.z * side,
                (rng.nextFloat() - 0.5f) * 2.2f, 1.5f + rng.nextFloat() * 1.4f, (rng.nextFloat() - 0.5f) * 2.2f,
                0.48f, 0.66f, sm.r, sm.g, sm.b
            )
        }
    }

    private fun spawnDustPlume(r: RacerState) {
        val dustScale = 0.56f + playerUpgrades.dustLevel * 0.06f
        val (dr, dg, db) = when (trackSpec.theme) {
            TrackTheme.ALPINE_SNOW -> Triple(0.90f, 0.94f, 0.99f)
            TrackTheme.CANYON_SUNSET -> Triple(0.84f, 0.50f, 0.28f)
            TrackTheme.DESERT_OASIS -> Triple(0.92f, 0.72f, 0.42f)
            else -> Triple(0.76f, 0.64f, 0.48f)
        }
        for (side in listOf(-0.9f, 0.9f)) {
            emitParticle(
                r.worldPos.x - r.forward.x * 1.85f + r.right.x * side,
                r.worldPos.y + 0.16f,
                r.worldPos.z - r.forward.z * 1.85f + r.right.z * side,
                -r.forward.x * (2.5f + rng.nextFloat() * 2.0f) + (rng.nextFloat() - 0.5f) * 1.8f,
                0.9f + rng.nextFloat() * 1.4f,
                -r.forward.z * (2.5f + rng.nextFloat() * 2.0f) + (rng.nextFloat() - 0.5f) * 1.8f,
                0.46f, dustScale, dr, dg, db
            )
        }
    }

    private fun spawnExhaustTrail(r: RacerState, cr: Float, cg: Float, cb: Float, count: Int) {
        for (k in 0 until count) {
            val side = if (k % 2 == 0) -0.36f else 0.36f
            emitParticle(
                r.worldPos.x - r.forward.x * 2.35f + r.right.x * side, r.worldPos.y + 0.36f,
                r.worldPos.z - r.forward.z * 2.35f + r.right.z * side,
                -r.forward.x * (6f + rng.nextFloat() * 4f) + (rng.nextFloat() - 0.5f),
                (rng.nextFloat() - 0.2f) * 1.2f,
                -r.forward.z * (6f + rng.nextFloat() * 4f) + (rng.nextFloat() - 0.5f),
                0.24f, 0.42f, cr, cg, cb
            )
        }
    }

    private fun spawnSparks(r: RacerState, sideSign: Float) {
        for (k in 0 until 7) {
            emitParticle(
                r.worldPos.x + r.right.x * sideSign * 1.1f, r.worldPos.y + 0.45f,
                r.worldPos.z + r.right.z * sideSign * 1.1f,
                -r.right.x * sideSign * (3f + rng.nextFloat() * 4f), 2.5f + rng.nextFloat() * 3.5f,
                -r.right.z * sideSign * (3f + rng.nextFloat() * 4f),
                0.28f, 0.24f, 1.0f, 0.80f, 0.22f
            )
        }
    }

    private fun spawnCoinBurst(pos: Vec3) {
        for (k in 0 until 8) {
            val a = (k / 8f) * 2f * PI.toFloat()
            emitParticle(pos.x, pos.y, pos.z, cos(a) * 4.5f, 2.5f + rng.nextFloat() * 2.5f, sin(a) * 4.5f, 0.35f, 0.28f, 1.0f, 0.88f, 0.22f)
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt; if (p.life <= 0f) { p.active = false; continue }
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt; p.vy -= 2.5f * dt
        }
    }

    private fun updateSkidMarks(dt: Float) {
        for (s in skidMarks) {
            if (!s.active) continue
            s.life -= dt; if (s.life <= 0f) s.active = false
        }
    }

    private fun buildHudSnapshot(): HudSnapshot {
        val player = racers.firstOrNull { it.isPlayer } ?: return HudSnapshot(phase = phase)
        val cw = cityWorld
        if (phase == RacePhase.FREE_ROAM && cw != null) {
            return HudSnapshot(
                phase = phase, speedKmh = (abs(player.speed) * 3.85f).toInt(),
                nitro = player.nitro, isNitroActive = player.nitroActive,
                isDrifting = player.drifting, isThrottling = input.throttlePressed,
                calloutText = calloutText, districtName = cw.districtAt(freeX, freeZ),
                playerNormX = cw.toMinimapX(freeX), playerNormZ = cw.toMinimapZ(freeZ),
                playerYawRad = freeYaw, beaconsCollected = beaconsCollected,
                beaconsTotal = cw.beacons.size, bestTrapKmh = bestTrapKmh,
                lastTrapKmh = lastTrapKmh, cameraMode = freeRoamCameraMode
            )
        }

        val dots = racers.map { r ->
            val mp = world.toMinimap(r.worldPos.x, r.worldPos.z)
            MinimapRacerDot(mp.x, mp.y, r.isPlayer, r.paintR, r.paintG, r.paintB)
        }
        val opp = racers.firstOrNull { !it.isPlayer }
        val gapMeters = if (isOnlineRace && opp != null) {
            ((player.totalProgress - opp.totalProgress) * world.spline.totalLength).toInt()
        } else 0
        val storyDone = activeStoryChapter?.let { checkStoryObjective(computeStanding(player), raceTimeMs, driftSessionPoints) } ?: false

        return HudSnapshot(
            phase = phase, countdownValue = lastCountdownInt.coerceIn(0, 3),
            speedKmh = (player.speed * 3.85f).toInt(),
            position = computeStanding(player), totalRacers = racers.size,
            lap = player.lap.coerceIn(1, activeLaps), totalLaps = activeLaps,
            raceTimeMs = raceTimeMs, currentLapMs = (raceTimeMs - player.lapStartMs).coerceAtLeast(0L),
            bestLapMs = player.bestLapMs, nitro = player.nitro,
            isNitroActive = player.nitroActive, isDrifting = player.drifting,
            driftCharge = driftCharge, driftPoints = driftChainPoints,
            driftSessionPoints = driftSessionPoints, driftCombo = driftCombo,
            isThrottling = input.throttlePressed, coinsThisRace = coinsThisRace,
            calloutText = calloutText, minimapRacers = dots,
            activeAiLabel = activeCareerStage?.aiTier?.label,
            isOnlineRace = isOnlineRace, onlineOpponentName = onlineOpponentName,
            onlineGapMeters = gapMeters, onlineOpponentProgress = opp?.totalProgress ?: 0f,
            storyChapterId = activeStoryChapter?.id,
            storyObjectiveLabel = activeStoryChapter?.objectiveLabel,
            storyObjectiveDone = storyDone,
            cameraMode = cameraMode
        )
    }
}
