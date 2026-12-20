package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.CarCustomization
import com.example.data.CareerStageProgress
import com.example.data.ControlMode
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.data.StoryChapterProgress
import com.example.data.TrackRecord
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val coins: Int = 250,
    val unlockedCarIds: List<String> = listOf("strada_gt"),
    val selectedCarId: String = "strada_gt",
    val selectedPaintId: String = "coral",
    val selectedTrackId: String = "costa_solar",
    val soundEnabled: Boolean = true,
    val controlMode: String = ControlMode.BUTTONS.name,
    val customization: Map<String, String> = CarCustomization().toFirestoreMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTrackRecord(
    val trackId: String = "",
    val bestRaceMs: Long = 0L,
    val bestLapMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCareerStage(
    val stageId: String = "",
    val bestPosition: Int = 0,
    val stars: Int = 0,
    val bestRaceMs: Long = 0L,
    val stageCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CompletionSummary(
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

class FirestoreGameRepository(
    private val firestore: FirebaseFirestore,
    private val userId: String
) {
    private val validCarIds = GameCatalog.cars.map { it.id }.toSet()
    private val userDocRef = firestore.collection("users").document(userId)
    private val recordsColRef = userDocRef.collection("records")
    private val careerColRef = userDocRef.collection("career")
    private val storyColRef = userDocRef.collection("story")

    private fun requireOwnerUid(): String {
        val authUid = Firebase.auth.currentUser?.uid
        check(!authUid.isNullOrBlank() && authUid == userId) {
            "Sessão inválida ou usuário não autenticado."
        }
        return authUid
    }

    private fun sanitizeUnlockedCars(raw: Any?): List<String> {
        val list = (raw as? List<*>)
            ?.filterIsInstance<String>()
            ?.map { it.trim() }
            ?.filter { it in validCarIds }
            ?.toMutableList()
            ?: mutableListOf()
        if ("strada_gt" !in list) {
            list.add(0, "strada_gt")
        }
        return list.distinct().take(30)
    }

    private fun readCustomization(raw: Any?): CarCustomization {
        val m = raw as? Map<*, *> ?: return CarCustomization()
        fun str(key: String, fallback: String): String =
            (m[key] as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length <= 32 } ?: fallback
        return CarCustomization(
            finishId = str("finishId", "metallic"),
            rimId = str("rimId", "silver"),
            spoilerId = str("spoilerId", "stock"),
            underglowId = str("underglowId", "none"),
            liveryId = str("liveryId", "none"),
            tintId = str("tintId", "dark"),
            stanceId = str("stanceId", "stock"),
            headlightId = str("headlightId", "white"),
            nitroFlameId = str("nitroFlameId", "cyan"),
            wheelStyleId = str("wheelStyleId", "spoke"),
            caliperId = str("caliperId", "red"),
            smokeId = str("smokeId", "white"),
            bodyKitId = str("bodyKitId", "stock"),
            hoodId = str("hoodId", "stock"),
            exhaustId = str("exhaustId", "dual"),
            camberId = str("camberId", "zero"),
            roofId = str("roofId", "body")
        )
    }

    private fun defaultProfileMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "coins" to 250,
        "unlockedCarIds" to listOf("strada_gt"),
        "selectedCarId" to "strada_gt",
        "selectedPaintId" to "coral",
        "selectedTrackId" to "costa_solar",
        "soundEnabled" to true,
        "controlMode" to ControlMode.BUTTONS.name,
        "customization" to CarCustomization().toFirestoreMap(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun readProfileFromSnapshot(snap: DocumentSnapshot?): PlayerProgress {
        if (snap == null || !snap.exists()) return PlayerProgress()
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return PlayerProgress()
        val coins = ((data["coins"] as? Number)?.toInt() ?: 250).coerceIn(0, 10_000_000)
        val unlocked = sanitizeUnlockedCars(data["unlockedCarIds"]).toSet()
        val selectedCar = (data["selectedCarId"] as? String)?.takeIf { it in unlocked } ?: "strada_gt"
        val selectedPaint = (data["selectedPaintId"] as? String) ?: "coral"
        val selectedTrack = (data["selectedTrackId"] as? String) ?: "costa_solar"
        val soundEnabled = (data["soundEnabled"] as? Boolean) ?: true
        val modeName = (data["controlMode"] as? String) ?: ControlMode.BUTTONS.name
        val mode = ControlMode.entries.firstOrNull { it.name == modeName } ?: ControlMode.BUTTONS
        val custom = readCustomization(data["customization"])
        return PlayerProgress(
            coins = coins,
            unlockedCarIds = unlocked,
            selectedCarId = selectedCar,
            selectedPaintId = selectedPaint,
            selectedTrackId = selectedTrack,
            soundEnabled = soundEnabled,
            controlMode = mode,
            customization = custom
        )
    }

    private fun readRecordFromSnapshot(snap: DocumentSnapshot): TrackRecord? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val trackId = (data["trackId"] as? String) ?: snap.id
        if (trackId.isBlank()) return null
        val bestRaceMs = ((data["bestRaceMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        val bestLapMs = ((data["bestLapMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        return TrackRecord(trackId = trackId, bestRaceMs = bestRaceMs, bestLapMs = bestLapMs)
    }

    private fun readCareerFromSnapshot(snap: DocumentSnapshot): CareerStageProgress? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val stageId = (data["stageId"] as? String) ?: snap.id
        if (stageId.isBlank()) return null
        val bestPosition = ((data["bestPosition"] as? Number)?.toInt() ?: 0).coerceIn(0, 4)
        val stars = ((data["stars"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
        val bestRaceMs = ((data["bestRaceMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        val stageCompleted = (data["stageCompleted"] as? Boolean) ?: false
        return CareerStageProgress(
            stageId = stageId,
            bestPosition = bestPosition,
            stars = stars,
            bestRaceMs = bestRaceMs,
            completed = stageCompleted
        )
    }

    private fun readStoryFromSnapshot(snap: DocumentSnapshot): StoryChapterProgress? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val chapterId = (data["chapterId"] as? String) ?: snap.id
        if (chapterId.isBlank()) return null
        return StoryChapterProgress(
            chapterId = chapterId,
            completed = (data["chapterCompleted"] as? Boolean) ?: false,
            bestPosition = ((data["bestPosition"] as? Number)?.toInt() ?: 0).coerceIn(0, 4),
            bestDriftPoints = ((data["bestDriftPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            bestRaceMs = ((data["bestRaceMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            choiceId = (data["choiceId"] as? String)?.takeIf { it.isNotBlank() }
        )
    }

    fun observeProgress(onError: (String) -> Unit): Flow<PlayerProgress> {
        val profileFlow = userDocRef.snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.GET, userDocRef.path)
                onError("Falha ao sincronizar perfil na nuvem.")
            }
        val recordsFlow = recordsColRef.snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.LIST, recordsColRef.path)
                onError("Falha ao sincronizar recordes na nuvem.")
            }
        val careerFlow = careerColRef.snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.LIST, careerColRef.path)
                onError("Falha ao sincronizar progresso da carreira.")
            }
        val storyFlow = storyColRef.snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.LIST, storyColRef.path)
                onError("Falha ao sincronizar progresso da história.")
            }

        return combine(profileFlow, recordsFlow, careerFlow, storyFlow) { profileSnap, recordsSnap, careerSnap, storySnap ->
            val base = readProfileFromSnapshot(profileSnap)
            val records = recordsSnap.documents.mapNotNull { readRecordFromSnapshot(it) }.associateBy { it.trackId }
            val career = careerSnap.documents.mapNotNull { readCareerFromSnapshot(it) }.associateBy { it.stageId }
            val story = storySnap.documents.mapNotNull { readStoryFromSnapshot(it) }.associateBy { it.chapterId }
            base.copy(records = records, careerProgress = career, storyProgress = story)
        }
    }

    suspend fun ensureProfileExists(): Result<Unit> = runFirestoreWrite(OperationType.CREATE, userDocRef.path) {
        val uid = requireOwnerUid()
        firestore.runTransaction { tx ->
            val snap = tx.get(userDocRef)
            if (!snap.exists()) {
                tx.set(userDocRef, defaultProfileMap(uid))
            }
        }.await()
    }

    suspend fun selectTrack(trackId: String): Result<Unit> =
        updateProfileFields(mapOf("selectedTrackId" to trackId))

    suspend fun selectPaint(paintId: String): Result<Unit> =
        updateProfileFields(mapOf("selectedPaintId" to paintId))

    suspend fun updateCustomization(custom: CarCustomization): Result<Unit> =
        updateProfileFields(mapOf("customization" to custom.toFirestoreMap()))

    suspend fun setSoundEnabled(enabled: Boolean): Result<Unit> =
        updateProfileFields(mapOf("soundEnabled" to enabled))

    suspend fun setControlMode(mode: ControlMode): Result<Unit> =
        updateProfileFields(mapOf("controlMode" to mode.name))

    suspend fun selectCar(carId: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, userDocRef.path) {
            val uid = requireOwnerUid()
            firestore.runTransaction { tx ->
                val snap = tx.get(userDocRef)
                if (!snap.exists()) {
                    tx.set(userDocRef, defaultProfileMap(uid))
                    return@runTransaction
                }
                val unlocked = sanitizeUnlockedCars(snap.get("unlockedCarIds"))
                if (carId in unlocked) {
                    tx.update(
                        userDocRef,
                        mapOf("selectedCarId" to carId, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }.await()
        }

    suspend fun buyAndEquipCar(carId: String, price: Int): Result<Boolean> =
        runFirestoreWrite(OperationType.WRITE, userDocRef.path) {
            val uid = requireOwnerUid()
            firestore.runTransaction { tx ->
                val snap = tx.get(userDocRef)
                val exists = snap.exists()
                val baseCoins = if (exists) ((snap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0) else 250
                val unlocked = if (exists) sanitizeUnlockedCars(snap.get("unlockedCarIds")).toMutableList() else mutableListOf("strada_gt")

                if (carId in unlocked) {
                    if (exists) {
                        tx.update(userDocRef, mapOf("selectedCarId" to carId, "updatedAt" to FieldValue.serverTimestamp()))
                    } else {
                        val map = defaultProfileMap(uid).toMutableMap()
                        map["selectedCarId"] = carId
                        tx.set(userDocRef, map)
                    }
                    return@runTransaction true
                }
                if (baseCoins < price || carId !in validCarIds) return@runTransaction false

                unlocked.add(carId)
                val sanitized = unlocked.distinct().take(30)
                if (exists) {
                    tx.update(
                        userDocRef,
                        mapOf(
                            "coins" to (baseCoins - price).coerceAtLeast(0),
                            "unlockedCarIds" to sanitized,
                            "selectedCarId" to carId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val map = defaultProfileMap(uid).toMutableMap()
                    map["coins"] = (baseCoins - price).coerceAtLeast(0)
                    map["unlockedCarIds"] = sanitized
                    map["selectedCarId"] = carId
                    tx.set(userDocRef, map)
                }
                true
            }.await()
        }

    suspend fun saveStoryChoice(chapterId: String, choiceId: String): Result<Unit> =
        runFirestoreWrite(OperationType.WRITE, storyColRef.document(chapterId).path) {
            requireOwnerUid()
            val ref = storyColRef.document(chapterId)
            firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    tx.update(
                        ref,
                        mapOf(
                            "choiceId" to choiceId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        ref,
                        mapOf(
                            "chapterId" to chapterId,
                            "chapterCompleted" to false,
                            "bestPosition" to 0,
                            "bestDriftPoints" to 0,
                            "bestRaceMs" to 0L,
                            "choiceId" to choiceId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }

    suspend fun recordRaceCompletion(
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
    ): Result<CompletionSummary> = runFirestoreWrite(OperationType.WRITE, userDocRef.path) {
        val uid = requireOwnerUid()
        val safeTotalMs = totalTimeMs.coerceIn(0L, 36_000_000L)
        val safeLapMs = bestLapMs.coerceIn(0L, 36_000_000L)
        val safePos = position.coerceIn(1, 4)
        val safeDrift = driftPoints.coerceIn(0, 500_000)
        val recordRef = recordsColRef.document(trackId)
        val stage = careerStageId?.let { GameCatalog.careerStageById(it) }
        val chapter = storyChapterId?.let { GameCatalog.storyChapterById(it) }
        val allStageRefs = GameCatalog.careerStages.associate { it.id to careerColRef.document(it.id) }
        val allStoryRefs = GameCatalog.storyChapters.associate { it.id to storyColRef.document(it.id) }

        firestore.runTransaction { tx ->
            val profileSnap = tx.get(userDocRef)
            val recordSnap = tx.get(recordRef)
            val stageSnaps = if (stage != null) allStageRefs.mapValues { (_, r) -> tx.get(r) } else emptyMap()
            val storySnaps = if (chapter != null) allStoryRefs.mapValues { (_, r) -> tx.get(r) } else emptyMap()

            val prevRaceMs = ((recordSnap.get("bestRaceMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
            val prevLapMs = ((recordSnap.get("bestLapMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
            val isNewRace = !recordSnap.exists() || prevRaceMs == 0L || safeTotalMs < prevRaceMs
            val isNewLap = safeLapMs > 0L && (!recordSnap.exists() || prevLapMs == 0L || safeLapMs < prevLapMs)
            val newBestRaceMs = if (isNewRace) safeTotalMs else prevRaceMs
            val newBestLapMs = if (isNewLap) safeLapMs else prevLapMs

            val profileExists = profileSnap.exists()
            val prevCoins = if (profileExists) ((profileSnap.get("coins") as? Number)?.toInt() ?: 250).coerceAtLeast(0) else 250
            val unlockedSet = if (profileExists) sanitizeUnlockedCars(profileSnap.get("unlockedCarIds")).toMutableSet() else mutableSetOf("strada_gt")

            var starsEarned = 0
            var careerBonus = 0
            var nextStageUnlockedName: String? = null
            val newlyUnlockedCars = mutableListOf<String>()

            if (stage != null) {
                val prevStageSnap = stageSnaps[stage.id]
                val stageExists = prevStageSnap?.exists() == true
                val wasCompleted = (prevStageSnap?.get("stageCompleted") as? Boolean) == true
                val prevBestPos = ((prevStageSnap?.get("bestPosition") as? Number)?.toInt() ?: 0).coerceIn(0, 4)
                val prevStars = ((prevStageSnap?.get("stars") as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                val prevStageBestMs = ((prevStageSnap?.get("bestRaceMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                starsEarned = when (safePos) { 1 -> 3; 2 -> 2; 3 -> 1; else -> 0 }
                val bestPos = if (prevBestPos == 0) safePos else minOf(prevBestPos, safePos)
                val bestStars = maxOf(prevStars, starsEarned)
                val bestStageTime = if (prevStageBestMs == 0L) safeTotalMs else minOf(prevStageBestMs, safeTotalMs)
                val nowCompleted = wasCompleted || starsEarned >= 1

                if (!wasCompleted && nowCompleted) {
                    careerBonus = stage.firstClearBonusCoins
                    nextStageUnlockedName = GameCatalog.nextCareerStage(stage.id)?.title
                }
                val stageRef = allStageRefs.getValue(stage.id)
                if (stageExists) {
                    tx.update(
                        stageRef,
                        mapOf(
                            "bestPosition" to bestPos, "stars" to bestStars,
                            "bestRaceMs" to bestStageTime, "stageCompleted" to nowCompleted,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        stageRef,
                        mapOf(
                            "stageId" to stage.id, "bestPosition" to bestPos, "stars" to bestStars,
                            "bestRaceMs" to bestStageTime, "stageCompleted" to nowCompleted,
                            "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val totalStarsAfter = stageSnaps.entries.sumOf { (id, snap) ->
                    if (id == stage.id) bestStars else ((snap.get("stars") as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                }
                for (car in GameCatalog.cars) {
                    if (car.unlockStars > 0 && totalStarsAfter >= car.unlockStars && car.id !in unlockedSet) {
                        unlockedSet.add(car.id)
                        newlyUnlockedCars.add(car.name)
                    }
                }
            }

            var storyReward = 0
            var nextChapterTitle: String? = null
            var storyCompletedNow = false

            if (chapter != null) {
                val prevSnap = storySnaps[chapter.id]
                val exists = prevSnap?.exists() == true
                val wasDone = (prevSnap?.get("chapterCompleted") as? Boolean) == true
                val prevBestPos = ((prevSnap?.get("bestPosition") as? Number)?.toInt() ?: 0).coerceIn(0, 4)
                val prevBestDrift = ((prevSnap?.get("bestDriftPoints") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                val prevBestMs = ((prevSnap?.get("bestRaceMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                val nowDone = wasDone || storyObjectiveMet
                val bestPos = if (prevBestPos == 0) safePos else minOf(prevBestPos, safePos)
                val bestDrift = maxOf(prevBestDrift, safeDrift)
                val bestMs = if (prevBestMs == 0L) safeTotalMs else minOf(prevBestMs, safeTotalMs)

                if (!wasDone && nowDone) {
                    storyReward = chapter.rewardCoins + storyChoiceBonusCoins.coerceAtLeast(0)
                    nextChapterTitle = GameCatalog.nextStoryChapter(chapter.id)?.title
                    val allDoneBefore = GameCatalog.storyChapters.all { ch ->
                        (storySnaps[ch.id]?.get("chapterCompleted") as? Boolean) == true
                    }
                    val allDoneAfter = GameCatalog.storyChapters.all { ch ->
                        if (ch.id == chapter.id) nowDone
                        else (storySnaps[ch.id]?.get("chapterCompleted") as? Boolean) == true
                    }
                    storyCompletedNow = !allDoneBefore && allDoneAfter
                }

                val chRef = allStoryRefs.getValue(chapter.id)
                if (exists) {
                    tx.update(
                        chRef,
                        mapOf(
                            "chapterCompleted" to nowDone,
                            "bestPosition" to bestPos,
                            "bestDriftPoints" to bestDrift,
                            "bestRaceMs" to bestMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        chRef,
                        mapOf(
                            "chapterId" to chapter.id,
                            "chapterCompleted" to nowDone,
                            "bestPosition" to bestPos,
                            "bestDriftPoints" to bestDrift,
                            "bestRaceMs" to bestMs,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            if (recordSnap.exists()) {
                tx.update(
                    recordRef,
                    mapOf("bestRaceMs" to newBestRaceMs, "bestLapMs" to newBestLapMs, "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                tx.set(
                    recordRef,
                    mapOf(
                        "trackId" to trackId, "bestRaceMs" to newBestRaceMs, "bestLapMs" to newBestLapMs,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val finalCoins = (prevCoins + baseCoinsEarned.coerceAtLeast(0) + careerBonus + storyReward).coerceIn(0, 10_000_000)
            val finalUnlocked = sanitizeUnlockedCars(unlockedSet.toList())
            if (profileExists) {
                tx.update(
                    userDocRef,
                    mapOf("coins" to finalCoins, "unlockedCarIds" to finalUnlocked, "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                val map = defaultProfileMap(uid).toMutableMap()
                map["coins"] = finalCoins
                map["unlockedCarIds"] = finalUnlocked
                tx.set(userDocRef, map)
            }

            CompletionSummary(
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
        }.await()
    }

    private suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, userDocRef.path) {
            val uid = requireOwnerUid()
            firestore.runTransaction { tx ->
                val snap = tx.get(userDocRef)
                if (!snap.exists()) {
                    val map = defaultProfileMap(uid).toMutableMap()
                    map.putAll(fields)
                    tx.set(userDocRef, map)
                } else {
                    val updateMap = fields.toMutableMap()
                    updateMap["updatedAt"] = FieldValue.serverTimestamp()
                    tx.update(userDocRef, updateMap)
                }
            }.await()
        }

    private suspend fun <T> runFirestoreWrite(
        operationType: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, operationType, path)
        Result.failure(e)
    }
}
