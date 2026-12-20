package com.example.data.local

import android.content.Context
import com.example.data.CarCustomization
import com.example.data.CarUpgrades
import com.example.data.CareerStageProgress
import com.example.data.ControlMode
import com.example.data.GameCatalog
import com.example.data.GraphicsQuality
import com.example.data.PlayerProgress
import com.example.data.StoryChapterProgress
import com.example.data.TrackRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalCompletionSummary(
    val isNewRaceRecord: Boolean,
    val isNewLapRecord: Boolean,
    val starsEarned: Int,
    val careerBonusCoins: Int,
    val unlockedNextStageName: String?,
    val unlockedCarNames: List<String>,
    val storyRewardCoins: Int = 0,
    val unlockedNextChapterTitle: String? = null,
    val storyCompletedNow: Boolean = false
)

/**
 * On-device persistence for Apex 3D player progress using SharedPreferences + JSON.
 * Used when cloud sync / Firebase is disabled so all solo modes, garage purchases,
 * records, career stars, and story choices persist seamlessly across app restarts.
 */
class LocalGameRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val validCarIds = GameCatalog.cars.map { it.id }.toSet()
    private val validTrackIds = GameCatalog.tracks.map { it.id }.toSet()
    private val lock = Any()

    private val _progress = MutableStateFlow(loadProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private fun updateAndPersist(transform: (PlayerProgress) -> PlayerProgress): PlayerProgress {
        synchronized(lock) {
            val next = transform(_progress.value)
            saveProgress(next)
            _progress.value = next
            return next
        }
    }

    fun selectTrack(trackId: String) {
        if (trackId !in validTrackIds) return
        updateAndPersist { it.copy(selectedTrackId = trackId) }
    }

    fun selectPaint(paintId: String) {
        updateAndPersist { it.copy(selectedPaintId = paintId) }
    }

    fun updateCustomization(custom: CarCustomization) {
        updateAndPersist { it.copy(customization = custom) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        updateAndPersist { it.copy(soundEnabled = enabled) }
    }

    fun setControlMode(mode: ControlMode) {
        updateAndPersist { it.copy(controlMode = mode) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        updateAndPersist { it.copy(graphicsQuality = quality) }
    }

    fun selectCar(carId: String) {
        updateAndPersist { current ->
            if (carId in current.unlockedCarIds) {
                current.copy(selectedCarId = carId)
            } else {
                current
            }
        }
    }

    /**
     * Attempts to equip [carId] if already owned, or purchase and equip it if the player
     * has at least [price] coins. Returns true if equipped/purchased, false if insufficient coins.
     */
    fun buyAndEquipCar(carId: String, price: Int): Boolean {
        if (carId !in validCarIds) return false
        var succeeded = false
        updateAndPersist { current ->
            if (carId in current.unlockedCarIds) {
                succeeded = true
                current.copy(selectedCarId = carId)
            } else if (current.coins >= price) {
                succeeded = true
                current.copy(
                    coins = (current.coins - price).coerceIn(0, MAX_COINS),
                    unlockedCarIds = current.unlockedCarIds + carId,
                    selectedCarId = carId
                )
            } else {
                succeeded = false
                current
            }
        }
        return succeeded
    }

    /**
     * Purchases the next level of [upgradeId] (Pneu, Areia, Pó, Motor, Turbo, Freios)
     * using coins earned by winning races. Returns true if upgraded.
     */
    fun buyUpgrade(upgradeId: String): Boolean {
        val spec = GameCatalog.upgradeById(upgradeId) ?: return false
        var succeeded = false
        updateAndPersist { current ->
            val level = current.upgrades.levelOf(upgradeId)
            val cost = spec.costForNextLevel(level) ?: return@updateAndPersist current
            if (current.coins >= cost) {
                succeeded = true
                current.copy(
                    coins = (current.coins - cost).coerceIn(0, MAX_COINS),
                    upgrades = current.upgrades.withLevel(upgradeId, level + 1)
                )
            } else {
                succeeded = false
                current
            }
        }
        return succeeded
    }

    fun saveStoryChoice(chapterId: String, choiceId: String) {
        updateAndPersist { current ->
            val existing = current.storyProgress[chapterId] ?: StoryChapterProgress(chapterId = chapterId)
            val updated = existing.copy(choiceId = choiceId)
            current.copy(storyProgress = current.storyProgress + (chapterId to updated))
        }
    }

    fun recordRaceCompletion(
        trackId: String,
        position: Int,
        totalTimeMs: Long,
        bestLapMs: Long,
        baseCoinsEarned: Int,
        careerStageId: String?,
        storyChapterId: String? = null,
        storyObjectiveMet: Boolean = false,
        driftPoints: Int = 0,
        storyChoiceBonusCoins: Int = 0
    ): LocalCompletionSummary {
        val safeTotalMs = totalTimeMs.coerceIn(0L, MAX_TIME_MS)
        val safeLapMs = bestLapMs.coerceIn(0L, MAX_TIME_MS)
        val safePos = position.coerceIn(1, 4)
        val safeDrift = driftPoints.coerceIn(0, MAX_DRIFT_POINTS)

        lateinit var summary: LocalCompletionSummary

        updateAndPersist { current ->
            val prevRecord = current.records[trackId]
            val isNewRace = prevRecord == null || prevRecord.bestRaceMs == 0L || safeTotalMs < prevRecord.bestRaceMs
            val isNewLap = safeLapMs > 0L && (prevRecord == null || prevRecord.bestLapMs == 0L || safeLapMs < prevRecord.bestLapMs)
            val updatedRecord = TrackRecord(
                trackId = trackId,
                bestRaceMs = if (isNewRace) safeTotalMs else prevRecord!!.bestRaceMs,
                bestLapMs = if (isNewLap) safeLapMs else prevRecord?.bestLapMs ?: 0L
            )
            val newRecords = current.records + (trackId to updatedRecord)

            val unlockedSet = current.unlockedCarIds.toMutableSet()
            var newCareer = current.careerProgress
            var starsEarned = 0
            var careerBonus = 0
            var nextStageUnlockedName: String? = null
            val newlyUnlockedCars = mutableListOf<String>()

            val stage = careerStageId?.let { GameCatalog.careerStageById(it) }
            if (stage != null) {
                val prevStage = current.careerProgress[stage.id]
                val wasCompleted = prevStage?.completed == true
                val prevBestPos = prevStage?.bestPosition ?: 0
                val prevStars = prevStage?.stars ?: 0
                val prevBestMs = prevStage?.bestRaceMs ?: 0L

                starsEarned = when (safePos) {
                    1 -> 3
                    2 -> 2
                    3 -> 1
                    else -> 0
                }
                val bestPos = if (prevBestPos == 0) safePos else minOf(prevBestPos, safePos)
                val bestStars = maxOf(prevStars, starsEarned)
                val bestStageTime = if (prevBestMs == 0L) safeTotalMs else minOf(prevBestMs, safeTotalMs)
                val nowCompleted = wasCompleted || starsEarned >= 1

                if (!wasCompleted && nowCompleted) {
                    nextStageUnlockedName = GameCatalog.nextCareerStage(stage.id)?.title
                }
                if (safePos == 1 && prevBestPos != 1) {
                    careerBonus = stage.firstClearBonusCoins
                }

                newCareer = current.careerProgress + (
                    stage.id to CareerStageProgress(
                        stageId = stage.id,
                        bestPosition = bestPos,
                        stars = bestStars,
                        bestRaceMs = bestStageTime,
                        completed = nowCompleted
                    )
                )

                val totalStarsAfter = newCareer.values.sumOf { it.stars }
                for (car in GameCatalog.cars) {
                    if (car.unlockStars > 0 && totalStarsAfter >= car.unlockStars && car.id !in unlockedSet) {
                        unlockedSet.add(car.id)
                        newlyUnlockedCars.add(car.name)
                    }
                }
            }

            var newStory = current.storyProgress
            var storyReward = 0
            var nextChapterTitle: String? = null
            var storyCompletedNow = false

            val chapter = storyChapterId?.let { GameCatalog.storyChapterById(it) }
            if (chapter != null) {
                val prevCh = current.storyProgress[chapter.id]
                val wasDone = prevCh?.completed == true
                val prevBestPos = prevCh?.bestPosition ?: 0
                val prevBestDrift = prevCh?.bestDriftPoints ?: 0
                val prevBestMs = prevCh?.bestRaceMs ?: 0L

                val nowDone = wasDone || storyObjectiveMet
                val bestPos = if (prevBestPos == 0) safePos else minOf(prevBestPos, safePos)
                val bestDrift = maxOf(prevBestDrift, safeDrift)
                val bestMs = if (prevBestMs == 0L) safeTotalMs else minOf(prevBestMs, safeTotalMs)

                newStory = current.storyProgress + (
                    chapter.id to StoryChapterProgress(
                        chapterId = chapter.id,
                        completed = nowDone,
                        bestPosition = bestPos,
                        bestDriftPoints = bestDrift,
                        bestRaceMs = bestMs,
                        choiceId = prevCh?.choiceId
                    )
                )

                if (!wasDone && nowDone) {
                    nextChapterTitle = GameCatalog.nextStoryChapter(chapter.id)?.title
                    val allDoneBefore = GameCatalog.storyChapters.all { current.storyProgress[it.id]?.completed == true }
                    val allDoneAfter = GameCatalog.storyChapters.all { newStory[it.id]?.completed == true }
                    storyCompletedNow = !allDoneBefore && allDoneAfter
                }
                if (safePos == 1 && prevBestPos != 1 && nowDone) {
                    storyReward = chapter.rewardCoins + storyChoiceBonusCoins.coerceAtLeast(0)
                }
            }

            val wonCoins = if (safePos == 1) {
                baseCoinsEarned.coerceAtLeast(0) + careerBonus + storyReward
            } else {
                0
            }
            val finalCoins = (current.coins + wonCoins).coerceIn(0, MAX_COINS)

            summary = LocalCompletionSummary(
                isNewRaceRecord = isNewRace,
                isNewLapRecord = isNewLap,
                starsEarned = starsEarned,
                careerBonusCoins = careerBonus,
                unlockedNextStageName = nextStageUnlockedName,
                unlockedCarNames = newlyUnlockedCars,
                storyRewardCoins = storyReward,
                unlockedNextChapterTitle = nextChapterTitle,
                storyCompletedNow = storyCompletedNow
            )

            current.copy(
                coins = finalCoins,
                unlockedCarIds = unlockedSet,
                records = newRecords,
                careerProgress = newCareer,
                storyProgress = newStory
            )
        }

        return summary
    }

    private fun loadProgress(): PlayerProgress {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null) ?: return PlayerProgress()
        return runCatching {
            val root = JSONObject(raw)
            val coins = root.optInt("coins", 250).coerceIn(0, MAX_COINS)

            val unlockedArr = root.optJSONArray("unlockedCarIds")
            val unlocked = mutableSetOf("strada_gt")
            if (unlockedArr != null) {
                for (i in 0 until unlockedArr.length()) {
                    val id = unlockedArr.optString(i).trim()
                    if (id in validCarIds) unlocked.add(id)
                }
            }

            val selectedCar = root.optString("selectedCarId", "strada_gt")
                .takeIf { it in unlocked } ?: "strada_gt"
            val selectedPaint = root.optString("selectedPaintId", "coral").ifBlank { "coral" }
            val selectedTrack = root.optString("selectedTrackId", "costa_solar")
                .takeIf { it in validTrackIds } ?: "costa_solar"
            val soundEnabled = root.optBoolean("soundEnabled", true)
            val modeName = root.optString("controlMode", ControlMode.BUTTONS.name)
            val controlMode = ControlMode.entries.firstOrNull { it.name == modeName } ?: ControlMode.BUTTONS
            val gfxName = root.optString("graphicsQuality", GraphicsQuality.HIGH.name)
            val graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == gfxName } ?: GraphicsQuality.HIGH

            val customObj = root.optJSONObject("customization")
            val customization = if (customObj != null) {
                fun s(key: String, fallback: String): String =
                    customObj.optString(key, fallback).trim().ifBlank { fallback }
                CarCustomization(
                    finishId = s("finishId", "metallic"),
                    rimId = s("rimId", "silver"),
                    spoilerId = s("spoilerId", "stock"),
                    underglowId = s("underglowId", "none"),
                    liveryId = s("liveryId", "none"),
                    tintId = s("tintId", "dark"),
                    stanceId = s("stanceId", "stock"),
                    headlightId = s("headlightId", "white"),
                    nitroFlameId = s("nitroFlameId", "cyan"),
                    wheelStyleId = s("wheelStyleId", "spoke"),
                    caliperId = s("caliperId", "red"),
                    smokeId = s("smokeId", "white"),
                    bodyKitId = s("bodyKitId", "stock"),
                    hoodId = s("hoodId", "stock"),
                    exhaustId = s("exhaustId", "dual"),
                    camberId = s("camberId", "zero"),
                    roofId = s("roofId", "body"),
                    interiorStyleId = s("interiorStyleId", "carbon_dark")
                )
            } else {
                CarCustomization()
            }

            val upObj = root.optJSONObject("upgrades")
            val upgrades = if (upObj != null) {
                CarUpgrades(
                    tireLevel = upObj.optInt("tireLevel", 0).coerceIn(0, 5),
                    sandLevel = upObj.optInt("sandLevel", 0).coerceIn(0, 5),
                    dustLevel = upObj.optInt("dustLevel", 0).coerceIn(0, 5),
                    engineLevel = upObj.optInt("engineLevel", 0).coerceIn(0, 5),
                    turboLevel = upObj.optInt("turboLevel", 0).coerceIn(0, 5),
                    brakeLevel = upObj.optInt("brakeLevel", 0).coerceIn(0, 5)
                )
            } else {
                CarUpgrades()
            }

            val recordsMap = mutableMapOf<String, TrackRecord>()
            root.optJSONObject("records")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val rec = obj.optJSONObject(key) ?: continue
                    recordsMap[key] = TrackRecord(
                        trackId = key,
                        bestRaceMs = rec.optLong("bestRaceMs", 0L).coerceAtLeast(0L),
                        bestLapMs = rec.optLong("bestLapMs", 0L).coerceAtLeast(0L)
                    )
                }
            }

            val careerMap = mutableMapOf<String, CareerStageProgress>()
            root.optJSONObject("careerProgress")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val st = obj.optJSONObject(key) ?: continue
                    careerMap[key] = CareerStageProgress(
                        stageId = key,
                        bestPosition = st.optInt("bestPosition", 0).coerceIn(0, 4),
                        stars = st.optInt("stars", 0).coerceIn(0, 3),
                        bestRaceMs = st.optLong("bestRaceMs", 0L).coerceAtLeast(0L),
                        completed = st.optBoolean("completed", false)
                    )
                }
            }

            val storyMap = mutableMapOf<String, StoryChapterProgress>()
            root.optJSONObject("storyProgress")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val ch = obj.optJSONObject(key) ?: continue
                    val choice = ch.optString("choiceId", "").takeIf { it.isNotBlank() }
                    storyMap[key] = StoryChapterProgress(
                        chapterId = key,
                        completed = ch.optBoolean("completed", false),
                        bestPosition = ch.optInt("bestPosition", 0).coerceIn(0, 4),
                        bestDriftPoints = ch.optInt("bestDriftPoints", 0).coerceAtLeast(0),
                        bestRaceMs = ch.optLong("bestRaceMs", 0L).coerceAtLeast(0L),
                        choiceId = choice
                    )
                }
            }

            PlayerProgress(
                coins = coins,
                unlockedCarIds = unlocked,
                selectedCarId = selectedCar,
                selectedPaintId = selectedPaint,
                selectedTrackId = selectedTrack,
                soundEnabled = soundEnabled,
                controlMode = controlMode,
                graphicsQuality = graphicsQuality,
                customization = customization,
                upgrades = upgrades,
                records = recordsMap,
                careerProgress = careerMap,
                storyProgress = storyMap
            )
        }.getOrElse {
            PlayerProgress()
        }
    }

    private fun saveProgress(p: PlayerProgress) {
        val root = JSONObject().apply {
            put("coins", p.coins)
            put("unlockedCarIds", JSONArray().apply {
                p.unlockedCarIds.forEach { put(it) }
            })
            put("selectedCarId", p.selectedCarId)
            put("selectedPaintId", p.selectedPaintId)
            put("selectedTrackId", p.selectedTrackId)
            put("soundEnabled", p.soundEnabled)
            put("controlMode", p.controlMode.name)
            put("graphicsQuality", p.graphicsQuality.name)
            put("customization", JSONObject().apply {
                p.customization.toFirestoreMap().forEach { (k, v) -> put(k, v) }
            })
            put("upgrades", JSONObject().apply {
                put("tireLevel", p.upgrades.tireLevel)
                put("sandLevel", p.upgrades.sandLevel)
                put("dustLevel", p.upgrades.dustLevel)
                put("engineLevel", p.upgrades.engineLevel)
                put("turboLevel", p.upgrades.turboLevel)
                put("brakeLevel", p.upgrades.brakeLevel)
            })
            put("records", JSONObject().apply {
                p.records.forEach { (trackId, rec) ->
                    put(trackId, JSONObject().apply {
                        put("bestRaceMs", rec.bestRaceMs)
                        put("bestLapMs", rec.bestLapMs)
                    })
                }
            })
            put("careerProgress", JSONObject().apply {
                p.careerProgress.forEach { (stageId, st) ->
                    put(stageId, JSONObject().apply {
                        put("bestPosition", st.bestPosition)
                        put("stars", st.stars)
                        put("bestRaceMs", st.bestRaceMs)
                        put("completed", st.completed)
                    })
                }
            })
            put("storyProgress", JSONObject().apply {
                p.storyProgress.forEach { (chapterId, ch) ->
                    put(chapterId, JSONObject().apply {
                        put("completed", ch.completed)
                        put("bestPosition", ch.bestPosition)
                        put("bestDriftPoints", ch.bestDriftPoints)
                        put("bestRaceMs", ch.bestRaceMs)
                        if (!ch.choiceId.isNullOrBlank()) {
                            put("choiceId", ch.choiceId)
                        }
                    })
                }
            })
        }
        prefs.edit().putString(KEY_PROGRESS_JSON, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "apex_local_save"
        private const val KEY_PROGRESS_JSON = "player_progress_v1"
        private const val MAX_COINS = 10_000_000
        private const val MAX_TIME_MS = 36_000_000L
        private const val MAX_DRIFT_POINTS = 500_000
    }
}
