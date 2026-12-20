package com.example.data

import com.example.R

enum class GameScreen {
    MENU,
    CAREER,
    STORY,
    TRACKS,
    GARAGE,
    ONLINE_LOBBY,
    RACING,
    FREE_ROAM,
    RESULT,
    GLOBAL_LEADERBOARD
}

enum class ControlMode {
    BUTTONS,
    TILT
}

enum class GraphicsQuality(
    val shortLabel: String,
    val label: String,
    val fogScale: Float,
    val maxParticles: Int,
    val maxSkidMarks: Int,
    val weatherCount: Int,
    val speedStreakCount: Int,
    val showSpectators: Boolean,
    val showBalloons: Boolean,
    val showUnderglow: Boolean,
    val showShadows: Boolean,
    val enableSpecular: Boolean,
    val cullDistanceSq: Float
) {
    MIN(
        shortLabel = "MÍN",
        label = "MÍNIMO",
        fogScale = 0.58f,
        maxParticles = 28,
        maxSkidMarks = 0,
        weatherCount = 0,
        speedStreakCount = 0,
        showSpectators = false,
        showBalloons = false,
        showUnderglow = false,
        showShadows = false,
        enableSpecular = false,
        cullDistanceSq = 65f * 65f
    ),
    LOW(
        shortLabel = "BAIXO",
        label = "BAIXO",
        fogScale = 0.72f,
        maxParticles = 60,
        maxSkidMarks = 28,
        weatherCount = 0,
        speedStreakCount = 0,
        showSpectators = false,
        showBalloons = true,
        showUnderglow = false,
        showShadows = true,
        enableSpecular = false,
        cullDistanceSq = 95f * 95f
    ),
    MEDIUM(
        shortLabel = "MÉDIO",
        label = "MÉDIO",
        fogScale = 0.88f,
        maxParticles = 100,
        maxSkidMarks = 60,
        weatherCount = 12,
        speedStreakCount = 12,
        showSpectators = true,
        showBalloons = true,
        showUnderglow = true,
        showShadows = true,
        enableSpecular = true,
        cullDistanceSq = 125f * 125f
    ),
    HIGH(
        shortLabel = "ALTO",
        label = "ALTO",
        fogScale = 1.0f,
        maxParticles = 140,
        maxSkidMarks = 85,
        weatherCount = 20,
        speedStreakCount = 20,
        showSpectators = true,
        showBalloons = true,
        showUnderglow = true,
        showShadows = true,
        enableSpecular = true,
        cullDistanceSq = 175f * 175f
    ),
    MAX(
        shortLabel = "MÁX",
        label = "MÁXIMO",
        fogScale = 1.25f,
        maxParticles = 180,
        maxSkidMarks = 110,
        weatherCount = 28,
        speedStreakCount = 26,
        showSpectators = true,
        showBalloons = true,
        showUnderglow = true,
        showShadows = true,
        enableSpecular = true,
        cullDistanceSq = 250f * 250f
    );

    fun next(): GraphicsQuality {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class RacePhase {
    MENU_ORBIT,
    GARAGE_ORBIT,
    COUNTDOWN,
    RACING,
    FREE_ROAM,
    PAUSED,
    FINISHED
}

enum class CarBodyStyle {
    STRADA_GT,
    VORTEX_RS,
    KITSUNE_DRIFT,
    APEX_TITAN,
    MUSCLE_V8,
    RALLY_WRC,
    LMP_PROTO,
    ROADSTER_SPYDER,
    CYBER_EV,
    TRUCK_BAJA
}

enum class CarCategory(val label: String) {
    ALL("TODOS"),
    GT("GT"),
    HYPER("HYPER"),
    JDM("JDM"),
    MUSCLE("MUSCLE"),
    RALLY("RALLY"),
    F1("F1 / LMP"),
    SPECIAL("ESPECIAL")
}

enum class GameServerRegion(
    val code: String,
    val label: String,
    val flag: String,
    val languageHint: String
) {
    BR("BR", "Brasil", "🇧🇷", "Português"),
    PT("PT", "Portugal", "🇵🇹", "Português"),
    EN("EN", "English", "🇺🇸", "English"),
    ES("ES", "Español", "🇪🇸", "Español"),
    EU("EU", "Europa", "🇪🇺", "Global"),
    JP("JP", "Japão", "🇯🇵", "日本語")
}

data class OnlinePresenceStats(
    val totalOnline: Int = 0,
    val byRegion: Map<String, Int> = emptyMap(),
    val activePlayers: List<String> = emptyList()
)

data class RacerTelemetry(
    val uid: String = "",
    val displayName: String = "Piloto",
    val carId: String = "strada_gt",
    val paintId: String = "coral",
    val splineDist: Float = 0f,
    val lateral: Float = 0f,
    val speed: Float = 0f,
    val slipAngle: Float = 0f,
    val bodyRoll: Float = 0f,
    val lap: Int = 1,
    val totalProgress: Float = 0f,
    val nitroActive: Boolean = false,
    val drifting: Boolean = false,
    val finished: Boolean = false,
    val finishTimeMs: Long = 0L,
    val ready: Boolean = false
)

data class OnlineRoomData(
    val roomCode: String = "",
    val region: String = GameServerRegion.BR.code,
    val trackId: String = "ponte_atlantica",
    val laps: Int = 3,
    val status: String = "WAITING", // WAITING, RACING, FINISHED
    val hostUid: String = "",
    val hostName: String = "Host",
    val guestUid: String? = null,
    val guestName: String? = null,
    val winnerUid: String? = null,
    val hostState: RacerTelemetry = RacerTelemetry(),
    val guestState: RacerTelemetry? = null,
    val memberUids: List<String> = emptyList()
)

data class PaintFinishOption(
    val id: String,
    val name: String,
    val specStrength: Float,
    val shininess: Float,
    val tintScale: Float = 1.0f
)

data class ColorOption(
    val id: String,
    val name: String,
    val r: Float,
    val g: Float,
    val b: Float
)

data class PartOption(
    val id: String,
    val name: String,
    val value: Float = 0f
)

data class CarCustomization(
    val finishId: String = "metallic",
    val rimId: String = "silver",
    val spoilerId: String = "stock",
    val underglowId: String = "none",
    val liveryId: String = "none",
    val tintId: String = "dark",
    val stanceId: String = "stock",
    val headlightId: String = "white",
    val nitroFlameId: String = "cyan",
    val wheelStyleId: String = "spoke",
    val caliperId: String = "red",
    val smokeId: String = "white",
    val bodyKitId: String = "stock",
    val hoodId: String = "stock",
    val exhaustId: String = "dual",
    val camberId: String = "zero",
    val roofId: String = "body",
    val interiorStyleId: String = "carbon_dark"
) {
    fun toFirestoreMap(): Map<String, String> = mapOf(
        "finishId" to finishId,
        "rimId" to rimId,
        "spoilerId" to spoilerId,
        "underglowId" to underglowId,
        "liveryId" to liveryId,
        "tintId" to tintId,
        "stanceId" to stanceId,
        "headlightId" to headlightId,
        "nitroFlameId" to nitroFlameId,
        "wheelStyleId" to wheelStyleId,
        "caliperId" to caliperId,
        "smokeId" to smokeId,
        "bodyKitId" to bodyKitId,
        "hoodId" to hoodId,
        "exhaustId" to exhaustId,
        "camberId" to camberId,
        "roofId" to roofId,
        "interiorStyleId" to interiorStyleId
    )
}

data class UpgradeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val bonusLabel: String,
    val maxLevel: Int = 5,
    val costs: List<Int> = listOf(120, 220, 360, 520, 750)
) {
    fun costForNextLevel(currentLevel: Int): Int? =
        if (currentLevel in 0 until maxLevel) costs.getOrElse(currentLevel) { costs.last() } else null
}

data class CarUpgrades(
    val tireLevel: Int = 0,
    val sandLevel: Int = 0,
    val dustLevel: Int = 0,
    val engineLevel: Int = 0,
    val turboLevel: Int = 0,
    val brakeLevel: Int = 0
) {
    val engineSpeedMult: Float get() = 1f + engineLevel.coerceIn(0, 5) * 0.032f
    val engineAccelMult: Float get() = 1f + engineLevel.coerceIn(0, 5) * 0.045f
    val tireHandlingMult: Float get() = 1f + tireLevel.coerceIn(0, 5) * 0.05f
    val tireGripBonus: Float get() = tireLevel.coerceIn(0, 5) * 0.9f
    val sandDragFactor: Float get() = (0.82f + sandLevel.coerceIn(0, 5) * 0.034f).coerceAtMost(0.99f)
    val dustNitroGainMult: Float get() = 1f + dustLevel.coerceIn(0, 5) * 0.08f
    val turboPowerBonus: Float get() = turboLevel.coerceIn(0, 5) * 0.035f
    val brakeDecelBonus: Float get() = brakeLevel.coerceIn(0, 5) * 5.0f

    val totalLevels: Int
        get() = tireLevel + sandLevel + dustLevel + engineLevel + turboLevel + brakeLevel

    fun levelOf(id: String): Int = when (id) {
        "tire" -> tireLevel
        "sand" -> sandLevel
        "dust" -> dustLevel
        "engine" -> engineLevel
        "turbo" -> turboLevel
        "brake" -> brakeLevel
        else -> 0
    }.coerceIn(0, 5)

    fun withLevel(id: String, level: Int): CarUpgrades {
        val clamped = level.coerceIn(0, 5)
        return when (id) {
            "tire" -> copy(tireLevel = clamped)
            "sand" -> copy(sandLevel = clamped)
            "dust" -> copy(dustLevel = clamped)
            "engine" -> copy(engineLevel = clamped)
            "turbo" -> copy(turboLevel = clamped)
            "brake" -> copy(brakeLevel = clamped)
            else -> this
        }
    }
}

enum class AiDifficultyTier(
    val level: Int,
    val label: String,
    val rivalSkills: List<Float>,
    val cornerBrakeFactor: Float,
    val rubberBandGain: Float
) {
    ROOKIE(1, "INICIANTE", listOf(0.88f, 0.92f, 0.96f), 0.86f, 0.30f),
    AMATEUR(2, "INTERMEDIÁRIO", listOf(0.95f, 0.99f, 1.03f), 0.90f, 0.38f),
    PRO(3, "AVANÇADO", listOf(1.00f, 1.04f, 1.08f), 0.93f, 0.44f),
    CHAMPION(4, "CAMPEÃO", listOf(1.05f, 1.09f, 1.13f), 0.96f, 0.48f)
}

data class CarSpec(
    val id: String,
    val name: String,
    val category: CarCategory,
    val style: CarBodyStyle,
    val price: Int,
    val unlockStars: Int,
    val maxSpeed: Float,       // m/s
    val acceleration: Float,   // m/s^2
    val handling: Float,       // steering factor
    val nitroPower: Float,     // extra speed multiplier
    val speedRating: Float,    // 0..1 for UI bar
    val accelRating: Float,    // 0..1 for UI bar
    val handlingRating: Float, // 0..1 for UI bar
    val tagline: String
)

data class PaintColor(
    val id: String,
    val name: String,
    val r: Float,
    val g: Float,
    val b: Float
)

data class TrackPoint3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val bankDeg: Float = 0f
)

enum class TrackTheme {
    COASTAL_DAY,
    CANYON_SUNSET,
    ALPINE_SNOW,
    NEON_NIGHT,
    SAKURA_DAY,
    DESERT_OASIS,
    OCEAN_BRIDGE,
    STADIUM_ONLINE,
    HARBOR_NIGHT,
    METRO_RAIN,
    CITADEL_SUNSET
}

data class TrackSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val difficulty: String,
    val theme: TrackTheme,
    val bannerRes: Int,
    val roadWidth: Float,
    val laps: Int,
    val onlineOnly: Boolean = false,
    val storyOnly: Boolean = false,
    val assetGeoJson: String? = null,
    val controlPoints: List<TrackPoint3D>,
    // Theme palette (linear-friendly 0..1 RGB)
    val skyTop: FloatArray,
    val skyBottom: FloatArray,
    val fogColor: FloatArray,
    val fogStart: Float,
    val fogEnd: Float,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val ambientSky: FloatArray,
    val ambientGround: FloatArray,
    val terrainColor: FloatArray,
    val shoulderColor: FloatArray,
    val asphaltColor: FloatArray,
    val curbColorA: FloatArray,
    val curbColorB: FloatArray,
    val railColor: FloatArray,
    val accentGlow: FloatArray
)

data class CareerStage(
    val id: String,
    val order: Int,
    val title: String,
    val trackId: String,
    val laps: Int,
    val aiTier: AiDifficultyTier,
    val requiredStageId: String?,
    val firstClearBonusCoins: Int,
    val rivalColors: List<Triple<Float, Float, Float>>
)

data class CareerStageProgress(
    val stageId: String,
    val bestPosition: Int = 0,
    val stars: Int = 0,
    val bestRaceMs: Long = 0L,
    val completed: Boolean = false
)

enum class StoryObjectiveType {
    WIN_PODIUM,
    DRIFT_TARGET,
    TIME_LIMIT,
    WIN_FIRST,
    BOSS_DUEL
}

data class StoryDialogueLine(
    val speaker: String,
    val role: String,
    val text: String,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val sceneTag: String = "",
    val emotion: String = ""
)

data class StoryCharacter(
    val id: String,
    val name: String,
    val role: String,
    val carLabel: String,
    val bio: String,
    val quote: String,
    val portraitRes: Int?,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val arcLabel: String
)

data class StoryChoiceOption(
    val id: String,
    val label: String,
    val consequence: String,
    val bonusCoins: Int = 0,
    val nitroStartBonus: Float = 0f,
    val driftBonusMult: Float = 1f
)

data class StoryChapter(
    val id: String,
    val act: Int,
    val actTitle: String,
    val order: Int,
    val title: String,
    val rivalName: String,
    val rivalCarLabel: String,
    val trackId: String,
    val laps: Int,
    val aiTier: AiDifficultyTier,
    val requiredChapterId: String?,
    val objectiveType: StoryObjectiveType,
    val objectiveLabel: String,
    val objectiveValue: Int = 1,
    val rewardCoins: Int,
    val rivalColors: List<Triple<Float, Float, Float>>,
    val introLines: List<StoryDialogueLine>,
    val outroLines: List<StoryDialogueLine>,
    val choices: List<StoryChoiceOption>
)

data class StoryChapterProgress(
    val chapterId: String,
    val completed: Boolean = false,
    val bestPosition: Int = 0,
    val bestDriftPoints: Int = 0,
    val bestRaceMs: Long = 0L,
    val choiceId: String? = null
)

data class TrackRecord(
    val trackId: String,
    val bestRaceMs: Long = 0L,
    val bestLapMs: Long = 0L
)

data class PlayerProgress(
    val coins: Int = 250,
    val unlockedCarIds: Set<String> = setOf("strada_gt"),
    val selectedCarId: String = "strada_gt",
    val selectedPaintId: String = "coral",
    val selectedTrackId: String = "costa_solar",
    val soundEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.BUTTONS,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val customization: CarCustomization = CarCustomization(),
    val upgrades: CarUpgrades = CarUpgrades(),
    val records: Map<String, TrackRecord> = emptyMap(),
    val careerProgress: Map<String, CareerStageProgress> = emptyMap(),
    val storyProgress: Map<String, StoryChapterProgress> = emptyMap()
) {
    val totalCareerStars: Int
        get() = careerProgress.values.sumOf { it.stars }

    val completedStoryChapters: Int
        get() = storyProgress.values.count { it.completed }

    val isStoryComplete: Boolean
        get() = GameCatalog.storyChapters.all { storyProgress[it.id]?.completed == true }

    val isFreeRoamUnlocked: Boolean
        get() = isStoryComplete

    val careerRankLabel: String
        get() = when {
            totalCareerStars >= 10 -> "CAMPEÃO APEX"
            totalCareerStars >= 7 -> "PILOTO PRO"
            totalCareerStars >= 3 -> "DESAFIANTE"
            else -> "NOVATO"
        }

    fun isStageUnlocked(stage: CareerStage): Boolean {
        val req = stage.requiredStageId ?: return true
        val prev = careerProgress[req] ?: return false
        return prev.stars >= 1
    }

    fun isStoryChapterUnlocked(chapter: StoryChapter): Boolean {
        val req = chapter.requiredChapterId ?: return true
        return storyProgress[req]?.completed == true
    }

    fun isTrackAccessible(track: TrackSpec): Boolean {
        if (track.storyOnly && !isStoryComplete) return false
        return true
    }
}

data class MinimapRacerDot(
    val x: Float,
    val y: Float,
    val isPlayer: Boolean,
    val r: Float,
    val g: Float,
    val b: Float
)

data class HudSnapshot(
    val phase: RacePhase = RacePhase.MENU_ORBIT,
    val countdownValue: Int = 3,
    val speedKmh: Int = 0,
    val position: Int = 1,
    val totalRacers: Int = 4,
    val lap: Int = 1,
    val totalLaps: Int = 3,
    val raceTimeMs: Long = 0L,
    val currentLapMs: Long = 0L,
    val bestLapMs: Long = 0L,
    val nitro: Float = 0.65f,
    val isNitroActive: Boolean = false,
    val isDrifting: Boolean = false,
    val driftCharge: Float = 0f,
    val driftPoints: Int = 0,
    val driftSessionPoints: Int = 0,
    val driftCombo: Int = 1,
    val isThrottling: Boolean = false,
    val coinsThisRace: Int = 0,
    val calloutText: String? = null,
    val minimapRacers: List<MinimapRacerDot> = emptyList(),
    val wrongWay: Boolean = false,
    val activeAiLabel: String? = null,
    val isOnlineRace: Boolean = false,
    val onlineOpponentName: String? = null,
    val onlineGapMeters: Int = 0,
    val onlineOpponentProgress: Float = 0f,
    val storyChapterId: String? = null,
    val storyObjectiveLabel: String? = null,
    val storyObjectiveDone: Boolean = false,
    // Free Roam telemetry
    val districtName: String = "",
    val playerNormX: Float = 0.5f,
    val playerNormZ: Float = 0.5f,
    val playerYawRad: Float = 0f,
    val beaconsCollected: Int = 0,
    val beaconsTotal: Int = 10,
    val bestTrapKmh: Int = 0,
    val lastTrapKmh: Int = 0,
    val cameraMode: Int = 0
)

data class RaceResult(
    val trackId: String,
    val trackName: String,
    val position: Int,
    val totalTimeMs: Long,
    val bestLapMs: Long,
    val coinsCollected: Int,
    val positionBonus: Int,
    val isNewRaceRecord: Boolean,
    val isNewLapRecord: Boolean,
    val careerStageId: String? = null,
    val careerStageTitle: String? = null,
    val starsEarned: Int = 0,
    val careerBonusCoins: Int = 0,
    val unlockedNextStageName: String? = null,
    val unlockedCarNames: List<String> = emptyList(),
    val isOnlineRace: Boolean = false,
    val onlineWon: Boolean = false,
    val onlineOpponentName: String? = null,
    val driftPoints: Int = 0,
    val driftBonusCoins: Int = 0,
    val storyChapterId: String? = null,
    val storyChapterTitle: String? = null,
    val storyObjectiveMet: Boolean = false,
    val storyRewardCoins: Int = 0,
    val unlockedNextChapterTitle: String? = null,
    val storyCompletedNow: Boolean = false,
    val previousBestRaceMs: Long = 0L
) {
    val totalCoinsEarned: Int
        get() = coinsCollected + positionBonus + careerBonusCoins + driftBonusCoins + storyRewardCoins
}

object GameCatalog {
    val cars: List<CarSpec> = listOf(
        // Original 4 starter / progression cars (IDs preserved!)
        CarSpec("strada_gt", "Strada GT", CarCategory.GT, CarBodyStyle.STRADA_GT, 0, 0, 62f, 30f, 1.00f, 1.38f, 0.72f, 0.76f, 0.80f, "Equilíbrio preciso em qualquer curva"),
        CarSpec("vortex_rs", "Vortex RS", CarCategory.HYPER, CarBodyStyle.VORTEX_RS, 350, 3, 70f, 32f, 0.96f, 1.46f, 0.88f, 0.82f, 0.76f, "Hipercarro veloz feito para retas"),
        CarSpec("kitsune_drift", "Kitsune Drift", CarCategory.JDM, CarBodyStyle.KITSUNE_DRIFT, 550, 6, 66f, 36f, 1.15f, 1.44f, 0.84f, 0.92f, 0.96f, "Arrancada brutal e controle ágil"),
        CarSpec("apex_titan", "Apex Titan", CarCategory.F1, CarBodyStyle.APEX_TITAN, 900, 9, 75f, 39f, 1.12f, 1.52f, 0.98f, 0.97f, 0.93f, "Protótipo lendário de campeonato"),
        // +20 cars across GT, HYPER, JDM, MUSCLE, RALLY, F1/LMP, SPECIAL (24 total)
        CarSpec("rosso_488", "Rosso 488 GT", CarCategory.GT, CarBodyStyle.STRADA_GT, 420, 0, 68f, 35f, 1.06f, 1.44f, 0.85f, 0.88f, 0.86f, "V8 italiano afinado para pista"),
        CarSpec("porsche_gt3", "Stuttgart GT3", CarCategory.GT, CarBodyStyle.STRADA_GT, 480, 0, 69f, 34f, 1.12f, 1.43f, 0.87f, 0.86f, 0.94f, "Precisão alemã em cada apex"),
        CarSpec("nsx_type_r", "Akira NSX-R", CarCategory.GT, CarBodyStyle.VORTEX_RS, 520, 0, 67f, 35f, 1.10f, 1.44f, 0.83f, 0.89f, 0.92f, "Motor central ágil e balanceado"),
        CarSpec("toro_svj", "Toro SVJ V12", CarCategory.HYPER, CarBodyStyle.VORTEX_RS, 780, 0, 76f, 38f, 1.02f, 1.50f, 0.96f, 0.95f, 0.84f, "Monstro atmosférico de alta velocidade"),
        CarSpec("skyline_r34", "Skyline R34 GT-R", CarCategory.JDM, CarBodyStyle.KITSUNE_DRIFT, 460, 0, 66f, 35f, 1.14f, 1.45f, 0.82f, 0.90f, 0.95f, "Lenda japonesa de rua e drift"),
        CarSpec("supra_mk4", "Supra MK4 Turbo", CarCategory.JDM, CarBodyStyle.KITSUNE_DRIFT, 440, 0, 67f, 34f, 1.06f, 1.48f, 0.84f, 0.87f, 0.86f, "Biturbo feito para explosão de nitro"),
        CarSpec("rx7_spirit", "RX-7 Spirit R", CarCategory.JDM, CarBodyStyle.STRADA_GT, 390, 0, 64f, 34f, 1.16f, 1.43f, 0.78f, 0.86f, 0.96f, "Rotativo leve que dança nas curvas"),
        CarSpec("silvia_s15", "Silvia S15 Spec-R", CarCategory.JDM, CarBodyStyle.KITSUNE_DRIFT, 320, 0, 63f, 33f, 1.18f, 1.42f, 0.75f, 0.84f, 0.97f, "Rei do drift nas serras japonesas"),
        CarSpec("mustang_gt", "Stallion GT V8", CarCategory.MUSCLE, CarBodyStyle.MUSCLE_V8, 340, 0, 65f, 35f, 0.96f, 1.46f, 0.81f, 0.88f, 0.76f, "Torque bruto americano e ronco grave"),
        CarSpec("charger_rt", "Charger R/T 70", CarCategory.MUSCLE, CarBodyStyle.MUSCLE_V8, 380, 0, 66f, 37f, 0.92f, 1.49f, 0.82f, 0.93f, 0.72f, "Clássico agressivo de arrancada"),
        CarSpec("camaro_zl1", "Viper ZL1 Track", CarCategory.MUSCLE, CarBodyStyle.MUSCLE_V8, 490, 0, 69f, 36f, 1.01f, 1.47f, 0.87f, 0.91f, 0.82f, "Muscle moderno com aerodinâmica de pista"),
        CarSpec("impreza_wrc", "Impreza WRC", CarCategory.RALLY, CarBodyStyle.RALLY_WRC, 410, 0, 63f, 36f, 1.16f, 1.42f, 0.76f, 0.91f, 0.96f, "Tração total imparável em qualquer piso"),
        CarSpec("lancer_evo", "Lancer Evo IX", CarCategory.RALLY, CarBodyStyle.RALLY_WRC, 430, 0, 64f, 36f, 1.15f, 1.43f, 0.78f, 0.92f, 0.95f, "Rali agressivo com saída forte de curva"),
        CarSpec("delta_hf", "Delta HF Integrale", CarCategory.RALLY, CarBodyStyle.RALLY_WRC, 360, 0, 61f, 34f, 1.17f, 1.41f, 0.73f, 0.86f, 0.96f, "Ícone clássico das etapas de montanha"),
        CarSpec("valkyrie_lm", "Valkyrie LM", CarCategory.HYPER, CarBodyStyle.LMP_PROTO, 860, 0, 77f, 39f, 1.11f, 1.53f, 0.99f, 0.98f, 0.92f, "Asa de solo inspirada na Fórmula 1"),
        CarSpec("audace_lmp1", "Audace LMP1", CarCategory.F1, CarBodyStyle.LMP_PROTO, 820, 0, 74f, 38f, 1.14f, 1.50f, 0.95f, 0.96f, 0.95f, "Protótipo de resistência 24 horas"),
        CarSpec("f1_silver", "F1 Silver Arrow", CarCategory.F1, CarBodyStyle.APEX_TITAN, 980, 0, 79f, 41f, 1.18f, 1.55f, 1.00f, 1.00f, 0.99f, "Monoposto extremo para o pódio online"),
        CarSpec("monza_spyder", "Monza Spyder", CarCategory.SPECIAL, CarBodyStyle.ROADSTER_SPYDER, 580, 0, 69f, 35f, 1.08f, 1.45f, 0.87f, 0.89f, 0.89f, "Conversível exótico sem teto"),
        CarSpec("neon_evx", "Neon EV-X", CarCategory.SPECIAL, CarBodyStyle.CYBER_EV, 690, 0, 72f, 40f, 1.10f, 1.48f, 0.92f, 0.99f, 0.91f, "Elétrico futurista de aceleração instantânea"),
        CarSpec("baja_raptor", "Baja Raptor 4x4", CarCategory.SPECIAL, CarBodyStyle.TRUCK_BAJA, 510, 0, 64f, 33f, 1.02f, 1.44f, 0.78f, 0.84f, 0.84f, "Picape de salto pronta para o modo livre")
    )

    val paints: List<PaintColor> = listOf(
        PaintColor("coral", "Laranja Apex", 1.0f, 0.35f, 0.12f),
        PaintColor("cyan", "Ciano Nitro", 0.0f, 0.82f, 0.98f),
        PaintColor("red", "Vermelho GT", 0.92f, 0.12f, 0.18f),
        PaintColor("gold", "Ouro Solar", 0.98f, 0.78f, 0.15f),
        PaintColor("emerald", "Verde Turbo", 0.12f, 0.86f, 0.48f),
        PaintColor("pearl", "Branco Pérola", 0.92f, 0.94f, 0.98f),
        PaintColor("violet", "Roxo Néon", 0.62f, 0.18f, 0.98f),
        PaintColor("cobalt", "Azul Cobalto", 0.10f, 0.34f, 0.96f),
        PaintColor("graphite", "Grafite Stealth", 0.22f, 0.25f, 0.31f),
        PaintColor("pink", "Rosa Tóquio", 0.98f, 0.22f, 0.62f)
    )

    val finishes: List<PaintFinishOption> = listOf(
        PaintFinishOption("metallic", "Metálico", 0.88f, 48f, 1.0f),
        PaintFinishOption("matte", "Fosco", 0.16f, 8f, 0.86f),
        PaintFinishOption("chrome", "Cromado", 1.0f, 96f, 1.08f),
        PaintFinishOption("satin", "Acetinado", 0.45f, 22f, 0.94f)
    )

    val rims: List<ColorOption> = listOf(
        ColorOption("silver", "Prata", 0.84f, 0.87f, 0.93f),
        ColorOption("gold", "Ouro", 0.98f, 0.78f, 0.20f),
        ColorOption("black", "Preto", 0.16f, 0.18f, 0.22f),
        ColorOption("bronze", "Bronze", 0.78f, 0.48f, 0.24f),
        ColorOption("cyan", "Ciano", 0.08f, 0.92f, 1.0f),
        ColorOption("red", "Vermelho", 0.94f, 0.18f, 0.22f)
    )

    val spoilers: List<PartOption> = listOf(
        PartOption("stock", "Original"),
        PartOption("gt_wing", "Asa GT"),
        PartOption("ducktail", "Ducktail"),
        PartOption("drift_pro", "Drift Pro"),
        PartOption("none", "Sem Asa")
    )

    val underglows: List<ColorOption> = listOf(
        ColorOption("none", "Desligado", 0f, 0f, 0f),
        ColorOption("cyan", "Ciano", 0.0f, 0.94f, 1.0f),
        ColorOption("orange", "Laranja", 1.0f, 0.42f, 0.08f),
        ColorOption("pink", "Rosa", 1.0f, 0.16f, 0.68f),
        ColorOption("green", "Verde", 0.12f, 0.98f, 0.46f),
        ColorOption("purple", "Roxo", 0.64f, 0.20f, 1.0f),
        ColorOption("red", "Vermelho", 1.0f, 0.14f, 0.14f)
    )

    val liveries: List<PartOption> = listOf(
        PartOption("none", "Lisa"),
        PartOption("stripe", "Faixa"),
        PartOption("dual_stripe", "Dupla"),
        PartOption("side_flash", "Lateral"),
        PartOption("racing_num", "Pista #7")
    )

    val tints: List<ColorOption> = listOf(
        ColorOption("dark", "Escuro", 0.08f, 0.12f, 0.18f),
        ColorOption("limo", "Fumê Total", 0.03f, 0.04f, 0.06f),
        ColorOption("blue", "Azulado", 0.08f, 0.22f, 0.42f),
        ColorOption("amber", "Âmbar", 0.36f, 0.20f, 0.06f),
        ColorOption("clear", "Claro", 0.38f, 0.48f, 0.58f)
    )

    val stances: List<PartOption> = listOf(
        PartOption("stock", "Original", 0f),
        PartOption("sport", "Esporte", -0.05f),
        PartOption("low", "Rebaixado", -0.10f),
        PartOption("slam", "Raspando", -0.14f),
        PartOption("rally", "Alto Rally", 0.08f)
    )

    val headlights: List<ColorOption> = listOf(
        ColorOption("white", "LED Branco", 0.96f, 0.98f, 1.0f),
        ColorOption("ice", "Xenon Gelo", 0.58f, 0.88f, 1.0f),
        ColorOption("yellow", "GT3 Amarelo", 1.0f, 0.86f, 0.22f),
        ColorOption("pink", "Néon Rosa", 1.0f, 0.32f, 0.78f),
        ColorOption("red", "Agressivo", 1.0f, 0.18f, 0.18f)
    )

    val nitroFlames: List<ColorOption> = listOf(
        ColorOption("cyan", "Ciano", 0.05f, 0.92f, 1.0f),
        ColorOption("orange", "Laranja", 1.0f, 0.50f, 0.08f),
        ColorOption("purple", "Roxo", 0.72f, 0.22f, 1.0f),
        ColorOption("green", "Verde", 0.18f, 1.0f, 0.42f),
        ColorOption("crimson", "Rubro", 1.0f, 0.14f, 0.26f)
    )

    val wheelStyles: List<PartOption> = listOf(
        PartOption("spoke", "Raios GT"),
        PartOption("deep_dish", "Tala Larga"),
        PartOption("aero", "Aero Disco"),
        PartOption("rally_mesh", "Mesh Rally")
    )

    val calipers: List<ColorOption> = listOf(
        ColorOption("red", "Vermelho", 0.96f, 0.14f, 0.16f),
        ColorOption("yellow", "Amarelo", 0.98f, 0.84f, 0.12f),
        ColorOption("cyan", "Ciano", 0.0f, 0.88f, 1.0f),
        ColorOption("lime", "Verde", 0.22f, 0.96f, 0.32f),
        ColorOption("silver", "Prata", 0.82f, 0.86f, 0.92f)
    )

    val smokeColors: List<ColorOption> = listOf(
        ColorOption("white", "Branca", 0.92f, 0.94f, 0.98f),
        ColorOption("cyan", "Ciano", 0.12f, 0.90f, 1.0f),
        ColorOption("pink", "Rosa", 1.0f, 0.24f, 0.72f),
        ColorOption("orange", "Laranja", 1.0f, 0.52f, 0.12f),
        ColorOption("purple", "Roxa", 0.68f, 0.24f, 1.0f),
        ColorOption("green", "Verde", 0.20f, 0.96f, 0.44f)
    )

    val bodyKits: List<PartOption> = listOf(
        PartOption("stock", "Original"),
        PartOption("street", "Street"),
        PartOption("widebody", "Widebody"),
        PartOption("gt_aero", "GT Aero")
    )

    val hoods: List<PartOption> = listOf(
        PartOption("stock", "Pintado"),
        PartOption("carbon", "Carbono"),
        PartOption("vented", "Entradas"),
        PartOption("blower", "Supercharger")
    )

    val exhausts: List<PartOption> = listOf(
        PartOption("dual", "Duplo"),
        PartOption("quad", "Quádruplo"),
        PartOption("center", "Central"),
        PartOption("titan", "Titânio")
    )

    val cambers: List<PartOption> = listOf(
        PartOption("zero", "0°", 0f),
        PartOption("sport", "-4°", 4f),
        PartOption("drift", "-8°", 8f),
        PartOption("stance", "-12°", 12f)
    )

    val roofs: List<PartOption> = listOf(
        PartOption("body", "Corpo"),
        PartOption("carbon", "Carbono"),
        PartOption("scoop", "Tomada Ar"),
        PartOption("lightbar", "Barra LED")
    )

    val upgrades: List<UpgradeSpec> = listOf(
        UpgradeSpec("tire", "Pneu", "Mais aderência nas curvas e controle no drift", "+5% curva / nv"),
        UpgradeSpec("sand", "Areia", "Reduz perda de velocidade na areia e zebra", "+3% tração / nv"),
        UpgradeSpec("dust", "Pó", "Filtro de admissão, rastro de poeira e carga de nitro", "+8% recarga / nv"),
        UpgradeSpec("engine", "Motor", "Aumenta velocidade máxima e arrancada", "+3% vel / +4% acel"),
        UpgradeSpec("turbo", "Turbo", "Potência extra quando o Nitro é ativado", "+3% nitro / nv"),
        UpgradeSpec("brake", "Freios", "Frenagem mais forte e entrada rápida em curva", "+5 freio / nv")
    )

    val interiorStyles: List<ColorOption> = listOf(
        ColorOption("carbon_dark", "Carbono", 0.22f, 0.26f, 0.34f),
        ColorOption("cyan_cockpit", "Ciano Neon", 0.0f, 0.88f, 1.0f),
        ColorOption("ember_sport", "Laranja Apex", 1.0f, 0.42f, 0.12f),
        ColorOption("alcantara_red", "Alcântara GT", 0.90f, 0.18f, 0.26f),
        ColorOption("gold_atelier", "Ouro GT", 0.98f, 0.78f, 0.20f),
        ColorOption("pearl_luxe", "Pérola Luxo", 0.90f, 0.93f, 0.98f)
    )

    val tracks: List<TrackSpec> = listOf(
        // Original 4 tracks
        TrackSpec(
            id = "costa_solar", name = "Costa Solar", subtitle = "Curvas rápidas à beira-mar",
            difficulty = "FÁCIL", theme = TrackTheme.COASTAL_DAY, bannerRes = R.drawable.img_track_costa_solar,
            roadWidth = 17.5f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 0.5f, -110f, 0f), TrackPoint3D(35f, 3.0f, -195f, -6f),
                TrackPoint3D(125f, 5.5f, -210f, -4f), TrackPoint3D(205f, 2.5f, -150f, -5f), TrackPoint3D(215f, 0.5f, -55f, -2f),
                TrackPoint3D(165f, 3.5f, 35f, -5f), TrackPoint3D(185f, 6.0f, 125f, 5f), TrackPoint3D(120f, 3.0f, 195f, -6f),
                TrackPoint3D(25f, 0.5f, 175f, -4f), TrackPoint3D(0f, 0f, 95f, 0f)
            ),
            skyTop = floatArrayOf(0.14f, 0.48f, 0.92f), skyBottom = floatArrayOf(0.66f, 0.88f, 0.99f),
            fogColor = floatArrayOf(0.64f, 0.85f, 0.97f), fogStart = 120f, fogEnd = 420f,
            sunDir = floatArrayOf(0.45f, 0.82f, 0.35f), sunColor = floatArrayOf(1.0f, 0.97f, 0.88f),
            ambientSky = floatArrayOf(0.55f, 0.72f, 0.92f), ambientGround = floatArrayOf(0.32f, 0.36f, 0.25f),
            terrainColor = floatArrayOf(0.08f, 0.62f, 0.78f), shoulderColor = floatArrayOf(0.92f, 0.82f, 0.56f),
            asphaltColor = floatArrayOf(0.24f, 0.26f, 0.30f), curbColorA = floatArrayOf(0.94f, 0.20f, 0.18f),
            curbColorB = floatArrayOf(0.96f, 0.96f, 0.98f), railColor = floatArrayOf(0.84f, 0.87f, 0.91f),
            accentGlow = floatArrayOf(0.0f, 0.90f, 1.0f)
        ),
        TrackSpec(
            id = "canion_dourado", name = "Cânion Dourado", subtitle = "Desníveis e paredões ao pôr do sol",
            difficulty = "MÉDIO", theme = TrackTheme.CANYON_SUNSET, bannerRes = R.drawable.img_track_canion_dourado,
            roadWidth = 16.0f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 2.5f, -115f, 0f), TrackPoint3D(40f, 9.0f, -205f, -7f),
                TrackPoint3D(140f, 14.0f, -230f, -5f), TrackPoint3D(225f, 8.0f, -165f, -6f), TrackPoint3D(180f, 4.0f, -65f, 7f),
                TrackPoint3D(235f, 10.5f, 25f, -7f), TrackPoint3D(205f, 13.0f, 140f, -6f), TrackPoint3D(110f, 5.5f, 195f, -5f),
                TrackPoint3D(22f, 1.5f, 145f, -4f), TrackPoint3D(0f, 0f, 75f, 0f)
            ),
            skyTop = floatArrayOf(0.28f, 0.14f, 0.44f), skyBottom = floatArrayOf(0.99f, 0.56f, 0.24f),
            fogColor = floatArrayOf(0.95f, 0.54f, 0.30f), fogStart = 110f, fogEnd = 390f,
            sunDir = floatArrayOf(-0.65f, 0.40f, -0.64f), sunColor = floatArrayOf(1.0f, 0.78f, 0.46f),
            ambientSky = floatArrayOf(0.76f, 0.45f, 0.52f), ambientGround = floatArrayOf(0.42f, 0.20f, 0.12f),
            terrainColor = floatArrayOf(0.78f, 0.36f, 0.18f), shoulderColor = floatArrayOf(0.66f, 0.28f, 0.14f),
            asphaltColor = floatArrayOf(0.21f, 0.19f, 0.22f), curbColorA = floatArrayOf(0.98f, 0.76f, 0.12f),
            curbColorB = floatArrayOf(0.95f, 0.92f, 0.88f), railColor = floatArrayOf(0.76f, 0.68f, 0.62f),
            accentGlow = floatArrayOf(1.0f, 0.68f, 0.16f)
        ),
        TrackSpec(
            id = "passo_alpino", name = "Passo Alpino", subtitle = "Serra nevada e curvas técnicas",
            difficulty = "AVANÇADO", theme = TrackTheme.ALPINE_SNOW, bannerRes = R.drawable.img_track_passo_alpino,
            roadWidth = 15.8f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 4.0f, -120f, 0f), TrackPoint3D(-35f, 11.0f, -195f, 6f),
                TrackPoint3D(40f, 16.5f, -245f, -7f), TrackPoint3D(145f, 13.0f, -220f, -6f), TrackPoint3D(210f, 7.0f, -135f, -6f),
                TrackPoint3D(150f, 12.0f, -45f, 8f), TrackPoint3D(220f, 15.0f, 55f, -7f), TrackPoint3D(140f, 8.0f, 170f, -6f),
                TrackPoint3D(28f, 2.0f, 155f, -5f), TrackPoint3D(0f, 0f, 85f, 0f)
            ),
            skyTop = floatArrayOf(0.20f, 0.56f, 0.96f), skyBottom = floatArrayOf(0.84f, 0.93f, 0.99f),
            fogColor = floatArrayOf(0.80f, 0.90f, 0.98f), fogStart = 105f, fogEnd = 385f,
            sunDir = floatArrayOf(0.55f, 0.72f, -0.42f), sunColor = floatArrayOf(1.0f, 0.96f, 0.90f),
            ambientSky = floatArrayOf(0.70f, 0.84f, 0.98f), ambientGround = floatArrayOf(0.56f, 0.64f, 0.76f),
            terrainColor = floatArrayOf(0.86f, 0.91f, 0.97f), shoulderColor = floatArrayOf(0.70f, 0.78f, 0.88f),
            asphaltColor = floatArrayOf(0.18f, 0.21f, 0.28f), curbColorA = floatArrayOf(0.08f, 0.62f, 0.98f),
            curbColorB = floatArrayOf(0.96f, 0.98f, 1.0f), railColor = floatArrayOf(0.52f, 0.36f, 0.22f),
            accentGlow = floatArrayOf(1.0f, 0.72f, 0.24f)
        ),
        TrackSpec(
            id = "circuito_neon", name = "Circuito Neon", subtitle = "Velocidade noturna entre arranha-céus",
            difficulty = "DIFÍCIL", theme = TrackTheme.NEON_NIGHT, bannerRes = R.drawable.img_track_circuito_neon,
            roadWidth = 15.5f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 0.5f, -125f, 0f), TrackPoint3D(55f, 4.0f, -210f, -7f),
                TrackPoint3D(145f, 7.0f, -190f, -6f), TrackPoint3D(140f, 2.0f, -100f, 7f), TrackPoint3D(215f, 5.0f, -35f, -8f),
                TrackPoint3D(235f, 9.0f, 75f, -6f), TrackPoint3D(155f, 5.0f, 165f, -7f), TrackPoint3D(85f, 1.5f, 120f, 6f),
                TrackPoint3D(20f, 0.5f, 175f, -6f), TrackPoint3D(0f, 0f, 95f, 0f)
            ),
            skyTop = floatArrayOf(0.03f, 0.04f, 0.14f), skyBottom = floatArrayOf(0.14f, 0.08f, 0.30f),
            fogColor = floatArrayOf(0.08f, 0.07f, 0.22f), fogStart = 95f, fogEnd = 360f,
            sunDir = floatArrayOf(0.35f, 0.80f, -0.45f), sunColor = floatArrayOf(0.60f, 0.82f, 1.0f),
            ambientSky = floatArrayOf(0.28f, 0.36f, 0.62f), ambientGround = floatArrayOf(0.14f, 0.08f, 0.22f),
            terrainColor = floatArrayOf(0.04f, 0.06f, 0.12f), shoulderColor = floatArrayOf(0.09f, 0.11f, 0.22f),
            asphaltColor = floatArrayOf(0.10f, 0.12f, 0.18f), curbColorA = floatArrayOf(0.0f, 0.92f, 1.0f),
            curbColorB = floatArrayOf(0.98f, 0.14f, 0.68f), railColor = floatArrayOf(0.28f, 0.36f, 0.54f),
            accentGlow = floatArrayOf(0.0f, 0.94f, 1.0f)
        ),
        // +2 new solo/general circuits
        TrackSpec(
            id = "sakura_touge", name = "Sakura Touge", subtitle = "Serra das cerejeiras e torii",
            difficulty = "MÉDIO", theme = TrackTheme.SAKURA_DAY, bannerRes = R.drawable.img_track_sakura_touge,
            roadWidth = 15.8f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 2f, -110f, 0f), TrackPoint3D(-35f, 8f, -195f, 8f),
                TrackPoint3D(45f, 14f, -245f, -7f), TrackPoint3D(135f, 10f, -205f, -6f), TrackPoint3D(115f, 5f, -110f, 7f),
                TrackPoint3D(205f, 11f, -35f, -8f), TrackPoint3D(190f, 9f, 90f, -7f), TrackPoint3D(115f, 4f, 175f, -6f),
                TrackPoint3D(28f, 1f, 155f, -5f), TrackPoint3D(0f, 0f, 80f, 0f)
            ),
            skyTop = floatArrayOf(0.32f, 0.58f, 0.92f), skyBottom = floatArrayOf(0.98f, 0.80f, 0.86f),
            fogColor = floatArrayOf(0.95f, 0.78f, 0.84f), fogStart = 110f, fogEnd = 400f,
            sunDir = floatArrayOf(0.50f, 0.65f, 0.55f), sunColor = floatArrayOf(1.0f, 0.92f, 0.88f),
            ambientSky = floatArrayOf(0.82f, 0.70f, 0.80f), ambientGround = floatArrayOf(0.36f, 0.34f, 0.28f),
            terrainColor = floatArrayOf(0.30f, 0.52f, 0.32f), shoulderColor = floatArrayOf(0.62f, 0.56f, 0.48f),
            asphaltColor = floatArrayOf(0.20f, 0.21f, 0.25f), curbColorA = floatArrayOf(0.96f, 0.28f, 0.52f),
            curbColorB = floatArrayOf(0.98f, 0.96f, 0.98f), railColor = floatArrayOf(0.76f, 0.24f, 0.24f),
            accentGlow = floatArrayOf(1.0f, 0.46f, 0.72f)
        ),
        TrackSpec(
            id = "dunas_fogo", name = "Dunas de Fogo", subtitle = "Oásis dourado e retas velozes",
            difficulty = "MÉDIO", theme = TrackTheme.DESERT_OASIS, bannerRes = R.drawable.img_track_dunas_fogo,
            roadWidth = 17.0f, laps = 3,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 1f, -130f, 0f), TrackPoint3D(65f, 5f, -220f, -6f),
                TrackPoint3D(180f, 8f, -210f, -5f), TrackPoint3D(245f, 4f, -110f, -5f), TrackPoint3D(220f, 2f, 25f, -3f),
                TrackPoint3D(170f, 6f, 145f, -6f), TrackPoint3D(85f, 3f, 200f, -5f), TrackPoint3D(15f, 1f, 150f, -4f),
                TrackPoint3D(0f, 0f, 80f, 0f)
            ),
            skyTop = floatArrayOf(0.22f, 0.42f, 0.86f), skyBottom = floatArrayOf(0.99f, 0.74f, 0.42f),
            fogColor = floatArrayOf(0.94f, 0.72f, 0.44f), fogStart = 120f, fogEnd = 420f,
            sunDir = floatArrayOf(-0.55f, 0.55f, 0.60f), sunColor = floatArrayOf(1.0f, 0.86f, 0.60f),
            ambientSky = floatArrayOf(0.76f, 0.66f, 0.58f), ambientGround = floatArrayOf(0.58f, 0.38f, 0.20f),
            terrainColor = floatArrayOf(0.88f, 0.64f, 0.34f), shoulderColor = floatArrayOf(0.76f, 0.50f, 0.24f),
            asphaltColor = floatArrayOf(0.22f, 0.20f, 0.22f), curbColorA = floatArrayOf(0.08f, 0.72f, 0.94f),
            curbColorB = floatArrayOf(0.98f, 0.96f, 0.90f), railColor = floatArrayOf(0.86f, 0.78f, 0.64f),
            accentGlow = floatArrayOf(1.0f, 0.54f, 0.14f)
        ),
        // +2 Online-exclusive circuits
        TrackSpec(
            id = "ponte_atlantica", name = "Ponte Atlântica", subtitle = "Duelando sobre o oceano em alta velocidade",
            difficulty = "ONLINE", theme = TrackTheme.OCEAN_BRIDGE, bannerRes = R.drawable.img_track_ponte_atlantica,
            roadWidth = 18.0f, laps = 3, onlineOnly = true,
            controlPoints = listOf(
                TrackPoint3D(0f, 10f, 0f, 0f), TrackPoint3D(0f, 10f, -150f, 0f), TrackPoint3D(40f, 14f, -250f, -5f),
                TrackPoint3D(150f, 16f, -265f, -4f), TrackPoint3D(250f, 12f, -175f, -5f), TrackPoint3D(255f, 10f, -20f, 0f),
                TrackPoint3D(220f, 13f, 125f, -6f), TrackPoint3D(120f, 14f, 210f, -5f), TrackPoint3D(25f, 10f, 175f, -4f),
                TrackPoint3D(0f, 10f, 95f, 0f)
            ),
            skyTop = floatArrayOf(0.08f, 0.42f, 0.90f), skyBottom = floatArrayOf(0.56f, 0.84f, 0.98f),
            fogColor = floatArrayOf(0.52f, 0.80f, 0.96f), fogStart = 135f, fogEnd = 460f,
            sunDir = floatArrayOf(0.60f, 0.72f, 0.35f), sunColor = floatArrayOf(1.0f, 0.98f, 0.92f),
            ambientSky = floatArrayOf(0.50f, 0.72f, 0.96f), ambientGround = floatArrayOf(0.14f, 0.32f, 0.54f),
            terrainColor = floatArrayOf(0.05f, 0.36f, 0.68f), shoulderColor = floatArrayOf(0.68f, 0.72f, 0.78f),
            asphaltColor = floatArrayOf(0.20f, 0.22f, 0.28f), curbColorA = floatArrayOf(0.0f, 0.92f, 1.0f),
            curbColorB = floatArrayOf(0.96f, 0.98f, 1.0f), railColor = floatArrayOf(0.84f, 0.90f, 0.96f),
            accentGlow = floatArrayOf(0.0f, 0.94f, 1.0f)
        ),
        TrackSpec(
            id = "arena_apex_online", name = "Arena Apex", subtitle = "Estádio lotado exclusivo para duelos 1v1",
            difficulty = "ONLINE", theme = TrackTheme.STADIUM_ONLINE, bannerRes = R.drawable.img_track_arena_apex,
            roadWidth = 17.5f, laps = 3, onlineOnly = true,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 1f, -120f, 0f), TrackPoint3D(55f, 4f, -190f, -8f),
                TrackPoint3D(155f, 4f, -185f, -8f), TrackPoint3D(205f, 2f, -95f, -6f), TrackPoint3D(165f, 1f, 0f, 6f),
                TrackPoint3D(210f, 4f, 95f, -8f), TrackPoint3D(140f, 5f, 180f, -8f), TrackPoint3D(35f, 2f, 165f, -6f),
                TrackPoint3D(0f, 0f, 90f, 0f)
            ),
            skyTop = floatArrayOf(0.04f, 0.05f, 0.16f), skyBottom = floatArrayOf(0.18f, 0.10f, 0.28f),
            fogColor = floatArrayOf(0.10f, 0.09f, 0.24f), fogStart = 100f, fogEnd = 380f,
            sunDir = floatArrayOf(0.20f, 0.92f, 0.30f), sunColor = floatArrayOf(0.95f, 0.88f, 1.0f),
            ambientSky = floatArrayOf(0.36f, 0.40f, 0.68f), ambientGround = floatArrayOf(0.18f, 0.12f, 0.24f),
            terrainColor = floatArrayOf(0.06f, 0.07f, 0.12f), shoulderColor = floatArrayOf(0.16f, 0.18f, 0.26f),
            asphaltColor = floatArrayOf(0.13f, 0.15f, 0.20f), curbColorA = floatArrayOf(1.0f, 0.42f, 0.08f),
            curbColorB = floatArrayOf(0.0f, 0.92f, 1.0f), railColor = floatArrayOf(0.38f, 0.44f, 0.58f),
            accentGlow = floatArrayOf(1.0f, 0.45f, 0.10f)
        ),
        // +3 Story-exclusive circuits (unlocked for Solo/Online once Story Mode completed!)
        TrackSpec(
            id = "distrito_porto", name = "Distrito do Porto", subtitle = "Docas industriais sob neblina noturna",
            difficulty = "HISTÓRIA", theme = TrackTheme.HARBOR_NIGHT, bannerRes = R.drawable.img_track_distrito_porto,
            roadWidth = 16.0f, laps = 3, storyOnly = true,
            controlPoints = listOf(
                TrackPoint3D(0f, 0f, 0f, 0f), TrackPoint3D(0f, 0f, -120f, 0f), TrackPoint3D(60f, 2f, -205f, -6f),
                TrackPoint3D(165f, 3f, -195f, -5f), TrackPoint3D(215f, 1f, -100f, -5f), TrackPoint3D(165f, 0f, -10f, 6f),
                TrackPoint3D(225f, 2f, 95f, -7f), TrackPoint3D(150f, 3f, 185f, -6f), TrackPoint3D(45f, 1f, 165f, -5f),
                TrackPoint3D(0f, 0f, 85f, 0f)
            ),
            skyTop = floatArrayOf(0.04f, 0.08f, 0.18f), skyBottom = floatArrayOf(0.18f, 0.20f, 0.28f),
            fogColor = floatArrayOf(0.12f, 0.15f, 0.24f), fogStart = 90f, fogEnd = 340f,
            sunDir = floatArrayOf(-0.35f, 0.72f, 0.55f), sunColor = floatArrayOf(1.0f, 0.74f, 0.42f),
            ambientSky = floatArrayOf(0.32f, 0.40f, 0.58f), ambientGround = floatArrayOf(0.14f, 0.16f, 0.22f),
            terrainColor = floatArrayOf(0.04f, 0.14f, 0.26f), shoulderColor = floatArrayOf(0.24f, 0.26f, 0.30f),
            asphaltColor = floatArrayOf(0.14f, 0.15f, 0.19f), curbColorA = floatArrayOf(1.0f, 0.66f, 0.12f),
            curbColorB = floatArrayOf(0.22f, 0.24f, 0.30f), railColor = floatArrayOf(0.46f, 0.48f, 0.52f),
            accentGlow = floatArrayOf(1.0f, 0.62f, 0.16f)
        ),
        TrackSpec(
            id = "noite_metropole", name = "Noite na Metrópole", subtitle = "Viadutos molhados de chuva neon",
            difficulty = "HISTÓRIA", theme = TrackTheme.METRO_RAIN, bannerRes = R.drawable.img_track_noite_metropole,
            roadWidth = 15.6f, laps = 3, storyOnly = true,
            controlPoints = listOf(
                TrackPoint3D(0f, 4f, 0f, 0f), TrackPoint3D(0f, 5f, -135f, 0f), TrackPoint3D(45f, 10f, -225f, -7f),
                TrackPoint3D(150f, 12f, -210f, -6f), TrackPoint3D(205f, 7f, -120f, -6f), TrackPoint3D(150f, 4f, -35f, 8f),
                TrackPoint3D(220f, 9f, 65f, -8f), TrackPoint3D(175f, 11f, 175f, -7f), TrackPoint3D(75f, 6f, 195f, -6f),
                TrackPoint3D(15f, 4f, 140f, -4f), TrackPoint3D(0f, 4f, 75f, 0f)
            ),
            skyTop = floatArrayOf(0.02f, 0.04f, 0.12f), skyBottom = floatArrayOf(0.10f, 0.12f, 0.28f),
            fogColor = floatArrayOf(0.07f, 0.09f, 0.22f), fogStart = 85f, fogEnd = 330f,
            sunDir = floatArrayOf(0.45f, 0.78f, -0.42f), sunColor = floatArrayOf(0.55f, 0.85f, 1.0f),
            ambientSky = floatArrayOf(0.24f, 0.36f, 0.62f), ambientGround = floatArrayOf(0.10f, 0.12f, 0.22f),
            terrainColor = floatArrayOf(0.05f, 0.06f, 0.11f), shoulderColor = floatArrayOf(0.12f, 0.14f, 0.22f),
            asphaltColor = floatArrayOf(0.08f, 0.10f, 0.15f), curbColorA = floatArrayOf(0.0f, 0.90f, 1.0f),
            curbColorB = floatArrayOf(0.92f, 0.18f, 0.98f), railColor = floatArrayOf(0.26f, 0.34f, 0.48f),
            accentGlow = floatArrayOf(0.88f, 0.22f, 1.0f)
        ),
        TrackSpec(
            id = "cidadela_apex", name = "Cidadela Apex", subtitle = "Grande final no topo da metrópole",
            difficulty = "HISTÓRIA", theme = TrackTheme.CITADEL_SUNSET, bannerRes = R.drawable.img_track_cidadela_apex,
            roadWidth = 16.5f, laps = 3, storyOnly = true,
            controlPoints = listOf(
                TrackPoint3D(0f, 8f, 0f, 0f), TrackPoint3D(0f, 10f, -135f, 0f), TrackPoint3D(50f, 18f, -225f, -7f),
                TrackPoint3D(165f, 22f, -230f, -6f), TrackPoint3D(240f, 16f, -145f, -7f), TrackPoint3D(195f, 12f, -45f, 7f),
                TrackPoint3D(245f, 19f, 65f, -8f), TrackPoint3D(165f, 17f, 175f, -7f), TrackPoint3D(65f, 11f, 185f, -6f),
                TrackPoint3D(12f, 8f, 125f, -4f), TrackPoint3D(0f, 8f, 65f, 0f)
            ),
            skyTop = floatArrayOf(0.24f, 0.10f, 0.34f), skyBottom = floatArrayOf(1.0f, 0.44f, 0.20f),
            fogColor = floatArrayOf(0.92f, 0.42f, 0.24f), fogStart = 115f, fogEnd = 420f,
            sunDir = floatArrayOf(-0.62f, 0.36f, -0.68f), sunColor = floatArrayOf(1.0f, 0.72f, 0.36f),
            ambientSky = floatArrayOf(0.80f, 0.44f, 0.50f), ambientGround = floatArrayOf(0.32f, 0.18f, 0.18f),
            terrainColor = floatArrayOf(0.20f, 0.18f, 0.26f), shoulderColor = floatArrayOf(0.58f, 0.48f, 0.46f),
            asphaltColor = floatArrayOf(0.18f, 0.18f, 0.24f), curbColorA = floatArrayOf(1.0f, 0.78f, 0.16f),
            curbColorB = floatArrayOf(0.96f, 0.96f, 1.0f), railColor = floatArrayOf(0.86f, 0.80f, 0.76f),
            accentGlow = floatArrayOf(1.0f, 0.78f, 0.18f)
        ),
        // +6 Real-World F1 Circuits loaded from downloaded GitHub GeoJSON assets (bacinger/f1-circuits, MIT)
        TrackSpec(
            id = "interlagos_gp", name = "Interlagos GP", subtitle = "São Paulo, Brasil • Traçado real",
            difficulty = "REAL • BR", theme = TrackTheme.COASTAL_DAY, bannerRes = R.drawable.img_track_costa_solar,
            roadWidth = 17.5f, laps = 3, assetGeoJson = "interlagos.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.12f, 0.44f, 0.90f), skyBottom = floatArrayOf(0.68f, 0.86f, 0.98f),
            fogColor = floatArrayOf(0.64f, 0.82f, 0.96f), fogStart = 140f, fogEnd = 560f,
            sunDir = floatArrayOf(0.55f, 0.72f, 0.42f), sunColor = floatArrayOf(1.0f, 0.96f, 0.86f),
            ambientSky = floatArrayOf(0.56f, 0.76f, 0.96f), ambientGround = floatArrayOf(0.20f, 0.34f, 0.18f),
            terrainColor = floatArrayOf(0.18f, 0.44f, 0.20f), shoulderColor = floatArrayOf(0.62f, 0.58f, 0.48f),
            asphaltColor = floatArrayOf(0.19f, 0.20f, 0.23f), curbColorA = floatArrayOf(0.0f, 0.68f, 0.32f),
            curbColorB = floatArrayOf(1.0f, 0.84f, 0.08f), railColor = floatArrayOf(0.86f, 0.90f, 0.94f),
            accentGlow = floatArrayOf(0.0f, 0.92f, 0.46f)
        ),
        TrackSpec(
            id = "monaco_gp", name = "Mônaco GP", subtitle = "Monte Carlo • Circuito de rua real",
            difficulty = "REAL • MC", theme = TrackTheme.OCEAN_BRIDGE, bannerRes = R.drawable.img_track_ponte_atlantica,
            roadWidth = 14.5f, laps = 3, assetGeoJson = "monaco.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.10f, 0.40f, 0.88f), skyBottom = floatArrayOf(0.62f, 0.85f, 0.98f),
            fogColor = floatArrayOf(0.58f, 0.80f, 0.96f), fogStart = 120f, fogEnd = 490f,
            sunDir = floatArrayOf(0.62f, 0.68f, 0.38f), sunColor = floatArrayOf(1.0f, 0.95f, 0.88f),
            ambientSky = floatArrayOf(0.52f, 0.72f, 0.94f), ambientGround = floatArrayOf(0.16f, 0.30f, 0.50f),
            terrainColor = floatArrayOf(0.06f, 0.38f, 0.68f), shoulderColor = floatArrayOf(0.72f, 0.72f, 0.76f),
            asphaltColor = floatArrayOf(0.18f, 0.20f, 0.24f), curbColorA = floatArrayOf(0.92f, 0.14f, 0.18f),
            curbColorB = floatArrayOf(0.98f, 0.98f, 0.98f), railColor = floatArrayOf(0.84f, 0.86f, 0.90f),
            accentGlow = floatArrayOf(0.98f, 0.22f, 0.26f)
        ),
        TrackSpec(
            id = "monza_gp", name = "Monza GP", subtitle = "Itália • Templo da velocidade real",
            difficulty = "REAL • IT", theme = TrackTheme.CANYON_SUNSET, bannerRes = R.drawable.img_track_canion_dourado,
            roadWidth = 18.0f, laps = 3, assetGeoJson = "monza.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.18f, 0.42f, 0.86f), skyBottom = floatArrayOf(0.96f, 0.78f, 0.52f),
            fogColor = floatArrayOf(0.86f, 0.74f, 0.58f), fogStart = 150f, fogEnd = 560f,
            sunDir = floatArrayOf(-0.48f, 0.60f, 0.62f), sunColor = floatArrayOf(1.0f, 0.90f, 0.72f),
            ambientSky = floatArrayOf(0.70f, 0.66f, 0.62f), ambientGround = floatArrayOf(0.24f, 0.36f, 0.18f),
            terrainColor = floatArrayOf(0.20f, 0.42f, 0.18f), shoulderColor = floatArrayOf(0.68f, 0.62f, 0.50f),
            asphaltColor = floatArrayOf(0.18f, 0.19f, 0.22f), curbColorA = floatArrayOf(0.0f, 0.62f, 0.30f),
            curbColorB = floatArrayOf(0.94f, 0.16f, 0.20f), railColor = floatArrayOf(0.82f, 0.84f, 0.86f),
            accentGlow = floatArrayOf(1.0f, 0.28f, 0.18f)
        ),
        TrackSpec(
            id = "spa_gp", name = "Spa-Francorchamps", subtitle = "Bélgica • Eau Rouge e subidas reais",
            difficulty = "REAL • BE", theme = TrackTheme.ALPINE_SNOW, bannerRes = R.drawable.img_track_passo_alpino,
            roadWidth = 17.0f, laps = 3, assetGeoJson = "spa.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.16f, 0.36f, 0.68f), skyBottom = floatArrayOf(0.76f, 0.84f, 0.92f),
            fogColor = floatArrayOf(0.70f, 0.78f, 0.88f), fogStart = 130f, fogEnd = 560f,
            sunDir = floatArrayOf(0.35f, 0.78f, 0.50f), sunColor = floatArrayOf(0.98f, 0.96f, 0.92f),
            ambientSky = floatArrayOf(0.58f, 0.68f, 0.82f), ambientGround = floatArrayOf(0.18f, 0.28f, 0.18f),
            terrainColor = floatArrayOf(0.18f, 0.34f, 0.20f), shoulderColor = floatArrayOf(0.52f, 0.56f, 0.52f),
            asphaltColor = floatArrayOf(0.17f, 0.18f, 0.21f), curbColorA = floatArrayOf(0.94f, 0.18f, 0.18f),
            curbColorB = floatArrayOf(0.98f, 0.82f, 0.12f), railColor = floatArrayOf(0.78f, 0.82f, 0.86f),
            accentGlow = floatArrayOf(0.34f, 0.82f, 1.0f)
        ),
        TrackSpec(
            id = "marina_bay_gp", name = "Marina Bay Night", subtitle = "Singapura • Pista noturna real",
            difficulty = "REAL • SG", theme = TrackTheme.NEON_NIGHT, bannerRes = R.drawable.img_track_circuito_neon,
            roadWidth = 16.5f, laps = 3, assetGeoJson = "marina_bay.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.02f, 0.04f, 0.14f), skyBottom = floatArrayOf(0.10f, 0.14f, 0.32f),
            fogColor = floatArrayOf(0.07f, 0.10f, 0.24f), fogStart = 110f, fogEnd = 460f,
            sunDir = floatArrayOf(0.25f, 0.90f, -0.35f), sunColor = floatArrayOf(0.62f, 0.88f, 1.0f),
            ambientSky = floatArrayOf(0.28f, 0.42f, 0.72f), ambientGround = floatArrayOf(0.12f, 0.14f, 0.24f),
            terrainColor = floatArrayOf(0.04f, 0.08f, 0.18f), shoulderColor = floatArrayOf(0.16f, 0.20f, 0.28f),
            asphaltColor = floatArrayOf(0.10f, 0.12f, 0.16f), curbColorA = floatArrayOf(0.0f, 0.94f, 1.0f),
            curbColorB = floatArrayOf(0.98f, 0.18f, 0.62f), railColor = floatArrayOf(0.32f, 0.44f, 0.64f),
            accentGlow = floatArrayOf(0.0f, 0.94f, 1.0f)
        ),
        TrackSpec(
            id = "yas_marina_gp", name = "Yas Marina Twilight", subtitle = "Abu Dhabi • Entardecer real",
            difficulty = "REAL • AE", theme = TrackTheme.DESERT_OASIS, bannerRes = R.drawable.img_track_dunas_fogo,
            roadWidth = 17.5f, laps = 3, assetGeoJson = "yas_marina.geojson",
            controlPoints = listOf(TrackPoint3D(0f,0f,0f), TrackPoint3D(0f,0f,-120f), TrackPoint3D(120f,4f,-120f), TrackPoint3D(120f,0f,40f)),
            skyTop = floatArrayOf(0.16f, 0.12f, 0.40f), skyBottom = floatArrayOf(0.98f, 0.50f, 0.28f),
            fogColor = floatArrayOf(0.84f, 0.46f, 0.34f), fogStart = 125f, fogEnd = 520f,
            sunDir = floatArrayOf(-0.62f, 0.38f, -0.68f), sunColor = floatArrayOf(1.0f, 0.78f, 0.48f),
            ambientSky = floatArrayOf(0.70f, 0.46f, 0.58f), ambientGround = floatArrayOf(0.36f, 0.24f, 0.20f),
            terrainColor = floatArrayOf(0.74f, 0.56f, 0.36f), shoulderColor = floatArrayOf(0.08f, 0.52f, 0.74f),
            asphaltColor = floatArrayOf(0.18f, 0.19f, 0.24f), curbColorA = floatArrayOf(0.0f, 0.78f, 0.98f),
            curbColorB = floatArrayOf(0.98f, 0.98f, 0.98f), railColor = floatArrayOf(0.76f, 0.84f, 0.92f),
            accentGlow = floatArrayOf(0.0f, 0.84f, 1.0f)
        )
    )

    val careerStages: List<CareerStage> = listOf(
        CareerStage("stage_costa", 1, "Copa Costa Solar", "costa_solar", 2, AiDifficultyTier.ROOKIE, null, 120, listOf(Triple(0.18f, 0.72f, 0.98f), Triple(0.98f, 0.78f, 0.14f), Triple(0.18f, 0.86f, 0.48f))),
        CareerStage("stage_canion", 2, "Desafio Cânion", "canion_dourado", 3, AiDifficultyTier.AMATEUR, "stage_costa", 200, listOf(Triple(0.94f, 0.22f, 0.18f), Triple(0.98f, 0.82f, 0.24f), Triple(0.22f, 0.52f, 0.94f))),
        CareerStage("stage_alpino", 3, "Rali Passo Alpino", "passo_alpino", 3, AiDifficultyTier.PRO, "stage_canion", 320, listOf(Triple(0.92f, 0.95f, 1.0f), Triple(0.06f, 0.68f, 0.98f), Triple(0.96f, 0.34f, 0.16f))),
        CareerStage("stage_neon", 4, "Final Circuito Neon", "circuito_neon", 3, AiDifficultyTier.CHAMPION, "stage_alpino", 500, listOf(Triple(0.98f, 0.14f, 0.68f), Triple(0.0f, 0.92f, 1.0f), Triple(0.56f, 0.28f, 1.0f)))
    )

    val storyChapters: List<StoryChapter> = listOf(
        // ATO 1 — ASCENSÃO NO PORTO
        StoryChapter(
            id = "ch_1_1", act = 1, actTitle = "ATO I • ASCENSÃO NO PORTO", order = 1,
            title = "Primeira Noite nas Docas", rivalName = "Vega", rivalCarLabel = "Silvia S15",
            trackId = "distrito_porto", laps = 2, aiTier = AiDifficultyTier.ROOKIE,
            requiredChapterId = null, objectiveType = StoryObjectiveType.WIN_PODIUM,
            objectiveLabel = "Termine no Pódio (Top 3)", objectiveValue = 3, rewardCoins = 180,
            rivalColors = listOf(Triple(0.0f, 0.88f, 0.98f), Triple(0.98f, 0.42f, 0.18f), Triple(0.72f, 0.78f, 0.88f)),
            introLines = listOf(
                StoryDialogueLine("Lia", "Mecânica", "Bem-vindo ao Distrito do Porto. Se provar seu valor hoje, a cidade abre as portas pra você.", 0.0f, 0.90f, 1.0f),
                StoryDialogueLine("Vega", "Rival das Docas", "Mais um novato querendo o trono? Segura essas curvas se conseguir!", 1.0f, 0.45f, 0.14f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Lia", "Mecânica", "Mandou bem demais! Seu nome já está circulando nos rádios da costa.", 0.0f, 0.90f, 1.0f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_1_1_a", "Acerto de Nitro", "+30% de nitro inicial", bonusCoins = 40, nitroStartBonus = 0.30f),
                StoryChoiceOption("ch_1_1_b", "Foco em Patrocínio", "+100 moedas extras", bonusCoins = 100)
            )
        ),
        StoryChapter(
            id = "ch_1_2", act = 1, actTitle = "ATO I • ASCENSÃO NO PORTO", order = 2,
            title = "Fumaça nas Cerejeiras", rivalName = "Kaito", rivalCarLabel = "RX-7 Spirit R",
            trackId = "sakura_touge", laps = 2, aiTier = AiDifficultyTier.ROOKIE,
            requiredChapterId = "ch_1_1", objectiveType = StoryObjectiveType.DRIFT_TARGET,
            objectiveLabel = "Faça 400 pontos de DRIFT", objectiveValue = 400, rewardCoins = 220,
            rivalColors = listOf(Triple(1.0f, 0.24f, 0.62f), Triple(0.96f, 0.92f, 0.98f), Triple(0.24f, 0.88f, 0.56f)),
            introLines = listOf(
                StoryDialogueLine("Kaito", "Mestre do Touge", "Velocidade sem estilo não vale nada na serra. Quero ver fumaça limpa nas curvas.", 1.0f, 0.34f, 0.72f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Kaito", "Mestre do Touge", "Respeito conquistado. O clã das docas espera você no duelo.", 1.0f, 0.34f, 0.72f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_1_2_a", "Pneus de Drift", "+35% pontos de drift", driftBonusMult = 1.35f),
                StoryChoiceOption("ch_1_2_b", "Bônus de Garagem", "+120 moedas extras", bonusCoins = 120)
            )
        ),
        StoryChapter(
            id = "ch_1_3", act = 1, actTitle = "ATO I • ASCENSÃO NO PORTO", order = 3,
            title = "Rei das Docas", rivalName = "Bruno", rivalCarLabel = "Charger R/T 70",
            trackId = "distrito_porto", laps = 2, aiTier = AiDifficultyTier.AMATEUR,
            requiredChapterId = "ch_1_2", objectiveType = StoryObjectiveType.BOSS_DUEL,
            objectiveLabel = "Vença o Chefe em 1º Lugar", objectiveValue = 1, rewardCoins = 300,
            rivalColors = listOf(Triple(0.96f, 0.14f, 0.20f), Triple(0.18f, 0.22f, 0.30f), Triple(0.98f, 0.76f, 0.16f)),
            introLines = listOf(
                StoryDialogueLine("Bruno", "Chefe do Porto", "Ninguém sai daqui com meu passe para a Metrópole sem me derrotar no mano a mano!", 1.0f, 0.22f, 0.22f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Bruno", "Chefe do Porto", "Você é rápido de verdade. Toma a credencial da Noite na Metrópole.", 1.0f, 0.22f, 0.22f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_1_3_a", "Pressão Turbo", "+35% nitro inicial", nitroStartBonus = 0.35f),
                StoryChoiceOption("ch_1_3_b", "Prêmio do Chefe", "+150 moedas extras", bonusCoins = 150)
            )
        ),
        // ATO 2 — NOITE NA METRÓPOLE
        StoryChapter(
            id = "ch_2_1", act = 2, actTitle = "ATO II • SOMBRAS DA METRÓPOLE", order = 4,
            title = "Chuva Neon", rivalName = "Nadia", rivalCarLabel = "Neon EV-X",
            trackId = "noite_metropole", laps = 2, aiTier = AiDifficultyTier.AMATEUR,
            requiredChapterId = "ch_1_3", objectiveType = StoryObjectiveType.WIN_PODIUM,
            objectiveLabel = "Termine no Pódio (Top 3)", objectiveValue = 3, rewardCoins = 320,
            rivalColors = listOf(Triple(0.76f, 0.22f, 1.0f), Triple(0.0f, 0.94f, 1.0f), Triple(0.98f, 0.18f, 0.62f)),
            introLines = listOf(
                StoryDialogueLine("Nadia", "Hacker da Equipe", "Asfalto molhado e câmeras da polícia ligadas. Mantém o ritmo nos viadutos!", 0.78f, 0.30f, 1.0f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Nadia", "Hacker da Equipe", "Passei seu carro limpo pelo radar. Próxima parada: o deserto.", 0.78f, 0.30f, 1.0f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_2_1_a", "Injeção de Nitro", "+40% nitro inicial", nitroStartBonus = 0.40f),
                StoryChoiceOption("ch_2_1_b", "Contrato Digital", "+150 moedas extras", bonusCoins = 150)
            )
        ),
        StoryChapter(
            id = "ch_2_2", act = 2, actTitle = "ATO II • SOMBRAS DA METRÓPOLE", order = 5,
            title = "Tempestade nas Dunas", rivalName = "Ramiro", rivalCarLabel = "Baja Raptor 4x4",
            trackId = "dunas_fogo", laps = 2, aiTier = AiDifficultyTier.PRO,
            requiredChapterId = "ch_2_1", objectiveType = StoryObjectiveType.TIME_LIMIT,
            objectiveLabel = "Conclua em até 95 segundos", objectiveValue = 95, rewardCoins = 360,
            rivalColors = listOf(Triple(1.0f, 0.60f, 0.12f), Triple(0.18f, 0.78f, 0.96f), Triple(0.94f, 0.86f, 0.62f)),
            introLines = listOf(
                StoryDialogueLine("Lia", "Mecânica", "O sindicato bloqueou a estrada principal. Vence o relógio pelas Dunas de Fogo!", 0.0f, 0.90f, 1.0f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Lia", "Mecânica", "Tempo surreal! Conseguimos entrar na janela da final da Metrópole.", 0.0f, 0.90f, 1.0f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_2_2_a", "Mistura Leve", "+45% nitro inicial", nitroStartBonus = 0.45f),
                StoryChoiceOption("ch_2_2_b", "Saque do Oásis", "+180 moedas extras", bonusCoins = 180)
            )
        ),
        StoryChapter(
            id = "ch_2_3", act = 2, actTitle = "ATO II • SOMBRAS DA METRÓPOLE", order = 6,
            title = "Sombra do Viaduto", rivalName = "Soren", rivalCarLabel = "Skyline R34 GT-R",
            trackId = "noite_metropole", laps = 3, aiTier = AiDifficultyTier.PRO,
            requiredChapterId = "ch_2_2", objectiveType = StoryObjectiveType.BOSS_DUEL,
            objectiveLabel = "Vença Soren em 1º Lugar", objectiveValue = 1, rewardCoins = 420,
            rivalColors = listOf(Triple(0.08f, 0.48f, 1.0f), Triple(0.94f, 0.96f, 1.0f), Triple(0.98f, 0.22f, 0.48f)),
            introLines = listOf(
                StoryDialogueLine("Soren", "Líder da Noite", "A Cidadela Apex não é para sonhadores. Mostra o que você aprendeu na chuva.", 0.16f, 0.62f, 1.0f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Soren", "Líder da Noite", "Impressionante. As luzes da Cidadela estão acesas para você.", 0.16f, 0.62f, 1.0f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_2_3_a", "Bônus de Drift", "+40% pontos de drift", driftBonusMult = 1.40f),
                StoryChoiceOption("ch_2_3_b", "Aposta da Noite", "+200 moedas extras", bonusCoins = 200)
            )
        ),
        // ATO 3 — COROA DA CIDADELA
        StoryChapter(
            id = "ch_3_1", act = 3, actTitle = "ATO III • COROA DA CIDADELA", order = 7,
            title = "Subida Dourada", rivalName = "Helena", rivalCarLabel = "Stuttgart GT3",
            trackId = "cidadela_apex", laps = 2, aiTier = AiDifficultyTier.PRO,
            requiredChapterId = "ch_2_3", objectiveType = StoryObjectiveType.DRIFT_TARGET,
            objectiveLabel = "Faça 700 pontos de DRIFT", objectiveValue = 700, rewardCoins = 450,
            rivalColors = listOf(Triple(0.98f, 0.80f, 0.18f), Triple(0.94f, 0.18f, 0.22f), Triple(0.20f, 0.88f, 0.64f)),
            introLines = listOf(
                StoryDialogueLine("Helena", "Campeã Regional", "Aqui no alto da Cidadela cada derrapagem decide o título. Sem erros.", 1.0f, 0.82f, 0.18f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Helena", "Campeã Regional", "Você domina o asfalto como poucos. Falta pouco para a coroa.", 1.0f, 0.82f, 0.18f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_3_1_a", "Pneus Macios", "+50% pontos de drift", driftBonusMult = 1.50f),
                StoryChoiceOption("ch_3_1_b", "Cota da Final", "+220 moedas extras", bonusCoins = 220)
            )
        ),
        StoryChapter(
            id = "ch_3_2", act = 3, actTitle = "ATO III • COROA DA CIDADELA", order = 8,
            title = "Semifinal Circuito Neon", rivalName = "Dante", rivalCarLabel = "Toro SVJ V12",
            trackId = "circuito_neon", laps = 3, aiTier = AiDifficultyTier.CHAMPION,
            requiredChapterId = "ch_3_1", objectiveType = StoryObjectiveType.WIN_FIRST,
            objectiveLabel = "Chegue em 1º Lugar", objectiveValue = 1, rewardCoins = 500,
            rivalColors = listOf(Triple(0.98f, 0.14f, 0.68f), Triple(0.0f, 0.94f, 1.0f), Triple(0.98f, 0.78f, 0.14f)),
            introLines = listOf(
                StoryDialogueLine("Dante", "Vice-Líder Apex", "Só passa um carro dessa semifinal. Acelera tudo!", 1.0f, 0.20f, 0.70f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Dante", "Vice-Líder Apex", "O trono te espera no pôr do sol da Cidadela.", 1.0f, 0.20f, 0.70f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_3_2_a", "Overboost", "+50% nitro inicial", nitroStartBonus = 0.50f),
                StoryChoiceOption("ch_3_2_b", "Bolsa do Pódio", "+250 moedas extras", bonusCoins = 250)
            )
        ),
        StoryChapter(
            id = "ch_3_3", act = 3, actTitle = "ATO III • COROA DA CIDADELA", order = 9,
            title = "O Grande Final: Lenda da Cidade", rivalName = "Marcus Apex", rivalCarLabel = "F1 Silver Arrow",
            trackId = "cidadela_apex", laps = 3, aiTier = AiDifficultyTier.CHAMPION,
            requiredChapterId = "ch_3_2", objectiveType = StoryObjectiveType.BOSS_DUEL,
            objectiveLabel = "Vença Marcus em 1º Lugar", objectiveValue = 1, rewardCoins = 750,
            rivalColors = listOf(Triple(0.98f, 0.84f, 0.20f), Triple(0.08f, 0.88f, 1.0f), Triple(0.96f, 0.22f, 0.18f)),
            introLines = listOf(
                StoryDialogueLine("Marcus Apex", "Lenda Suprema", "Chegaste longe. Vença-me agora e toda a cidade será sua no Modo Livre!", 1.0f, 0.86f, 0.22f)
            ),
            outroLines = listOf(
                StoryDialogueLine("Lia", "Mecânica", "LENDA! A cidade inteira e as 3 pistas secretas agora estão liberadas no Modo Livre e Solo!", 0.0f, 0.94f, 0.52f)
            ),
            choices = listOf(
                StoryChoiceOption("ch_3_3_a", "Nitro Supremo", "+60% nitro inicial", nitroStartBonus = 0.60f),
                StoryChoiceOption("ch_3_3_b", "Prêmio da Coroa", "+400 moedas extras", bonusCoins = 400)
            )
        )
    )

    fun carById(id: String): CarSpec = cars.firstOrNull { it.id == id } ?: cars.first()
    fun paintById(id: String): PaintColor = paints.firstOrNull { it.id == id } ?: paints.first()
    fun finishById(id: String): PaintFinishOption = finishes.firstOrNull { it.id == id } ?: finishes.first()
    fun rimById(id: String): ColorOption = rims.firstOrNull { it.id == id } ?: rims.first()
    fun spoilerById(id: String): PartOption = spoilers.firstOrNull { it.id == id } ?: spoilers.first()
    fun underglowById(id: String): ColorOption = underglows.firstOrNull { it.id == id } ?: underglows.first()
    fun liveryById(id: String): PartOption = liveries.firstOrNull { it.id == id } ?: liveries.first()
    fun tintById(id: String): ColorOption = tints.firstOrNull { it.id == id } ?: tints.first()
    fun stanceById(id: String): PartOption = stances.firstOrNull { it.id == id } ?: stances.first()
    fun headlightById(id: String): ColorOption = headlights.firstOrNull { it.id == id } ?: headlights.first()
    fun nitroFlameById(id: String): ColorOption = nitroFlames.firstOrNull { it.id == id } ?: nitroFlames.first()
    fun wheelStyleById(id: String): PartOption = wheelStyles.firstOrNull { it.id == id } ?: wheelStyles.first()
    fun caliperById(id: String): ColorOption = calipers.firstOrNull { it.id == id } ?: calipers.first()
    fun smokeById(id: String): ColorOption = smokeColors.firstOrNull { it.id == id } ?: smokeColors.first()
    fun bodyKitById(id: String): PartOption = bodyKits.firstOrNull { it.id == id } ?: bodyKits.first()
    fun hoodById(id: String): PartOption = hoods.firstOrNull { it.id == id } ?: hoods.first()
    fun exhaustById(id: String): PartOption = exhausts.firstOrNull { it.id == id } ?: exhausts.first()
    fun camberById(id: String): PartOption = cambers.firstOrNull { it.id == id } ?: cambers.first()
    fun roofById(id: String): PartOption = roofs.firstOrNull { it.id == id } ?: roofs.first()
    fun upgradeById(id: String): UpgradeSpec? = upgrades.firstOrNull { it.id == id }
    fun interiorStyleById(id: String): ColorOption = interiorStyles.firstOrNull { it.id == id } ?: interiorStyles.first()
    fun trackById(id: String): TrackSpec = tracks.firstOrNull { it.id == id } ?: tracks.first()
    fun careerStageById(id: String): CareerStage? = careerStages.firstOrNull { it.id == id }
    fun nextCareerStage(afterId: String): CareerStage? = careerStages.firstOrNull { it.requiredStageId == afterId }
    fun storyChapterById(id: String): StoryChapter? = storyChapters.firstOrNull { it.id == id }
    fun nextStoryChapter(afterId: String): StoryChapter? = storyChapters.firstOrNull { it.requiredChapterId == afterId }
    fun regionByCode(code: String): GameServerRegion =
        GameServerRegion.entries.firstOrNull { it.code == code } ?: GameServerRegion.BR
}
