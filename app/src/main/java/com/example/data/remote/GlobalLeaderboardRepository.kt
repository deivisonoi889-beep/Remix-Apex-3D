package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class GlobalLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    val displayName: String = "Piloto",
    val carId: String = "strada_gt",
    val carName: String = "Strada GT",
    val bestRaceMs: Long = 0L,
    val bestLapMs: Long = 0L,
    val laps: Int = 3,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class GlobalLeaderboardRepository(context: Context) {
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun entryDoc(trackId: String, userId: String) =
        firestore.collection("globalLeaderboards")
            .document(trackId)
            .collection("entries")
            .document(userId)

    private fun trackEntriesQuery(trackId: String) =
        firestore.collection("globalLeaderboards")
            .document(trackId)
            .collection("entries")
            .orderBy("bestRaceMs", Query.Direction.ASCENDING)
            .limit(50)

    fun currentUserId(): String? = runCatching {
        Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun currentDisplayName(): String {
        val raw = runCatching { Firebase.auth.currentUser?.displayName }.getOrNull()
        val fallback = runCatching { Firebase.auth.currentUser?.email?.substringBefore("@") }.getOrNull()
        return (raw?.takeIf { it.isNotBlank() } ?: fallback?.takeIf { it.isNotBlank() } ?: "Piloto")
            .trim()
            .take(32)
    }

    fun observeTrackLeaderboard(trackId: String): Flow<List<GlobalLeaderboardEntry>> {
        val uid = currentUserId() ?: return flowOf(emptyList())
        if (uid.isBlank() || trackId.isBlank()) return flowOf(emptyList())
        val path = "globalLeaderboards/$trackId/entries"
        return trackEntriesQuery(trackId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.getData(ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                    val raceMs = (data["bestRaceMs"] as? Number)?.toLong() ?: return@mapNotNull null
                    if (raceMs < 1000L) return@mapNotNull null
                    GlobalLeaderboardEntry(
                        id = doc.id,
                        userId = (data["userId"] as? String) ?: doc.id,
                        trackId = (data["trackId"] as? String) ?: trackId,
                        displayName = (data["displayName"] as? String)?.take(32)?.ifBlank { "Piloto" } ?: "Piloto",
                        carId = (data["carId"] as? String) ?: "strada_gt",
                        carName = (data["carName"] as? String)?.take(40)?.ifBlank { "Carro" } ?: "Carro",
                        bestRaceMs = raceMs,
                        bestLapMs = (data["bestLapMs"] as? Number)?.toLong()?.coerceAtLeast(500L) ?: raceMs,
                        laps = (data["laps"] as? Number)?.toInt()?.coerceIn(1, 10) ?: 3,
                        createdAt = data["createdAt"] as? Timestamp,
                        updatedAt = data["updatedAt"] as? Timestamp
                    )
                }.sortedBy { it.bestRaceMs }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                if (error is Exception) {
                    logFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun submitRaceTime(
        trackId: String,
        carId: String,
        carName: String,
        totalTimeMs: Long,
        bestLapMs: Long,
        laps: Int
    ): Result<Boolean> {
        val uid = currentUserId() ?: return Result.success(false)
        if (trackId.isBlank() || totalTimeMs < 1000L || totalTimeMs > 36_000_000L) {
            return Result.success(false)
        }
        val safeLapMs = bestLapMs.coerceIn(500L, 36_000_000L)
        val safeLaps = laps.coerceIn(1, 10)
        val safeCarId = carId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "strada_gt" }
        val safeCarName = carName.trim().take(40).ifBlank { "Carro" }
        val safeDisplayName = currentDisplayName()
        val path = "globalLeaderboards/$trackId/entries/$uid"

        return try {
            val ref = entryDoc(trackId, uid)
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                val existingBest = (existingSnap.get("bestRaceMs") as? Number)?.toLong() ?: Long.MAX_VALUE
                if (totalTimeMs >= existingBest) {
                    return Result.success(false)
                }
                ref.update(
                    mapOf(
                        "displayName" to safeDisplayName,
                        "carId" to safeCarId,
                        "carName" to safeCarName,
                        "bestRaceMs" to totalTimeMs,
                        "bestLapMs" to safeLapMs,
                        "laps" to safeLaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "trackId" to trackId,
                        "displayName" to safeDisplayName,
                        "carId" to safeCarId,
                        "carName" to safeCarName,
                        "bestRaceMs" to totalTimeMs,
                        "bestLapMs" to safeLapMs,
                        "laps" to safeLaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
