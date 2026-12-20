package com.example.data.remote

import com.example.data.GameServerRegion
import com.example.data.OnlinePresenceStats
import com.example.data.OnlineRoomData
import com.example.data.RacerTelemetry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class OnlineMultiplayerRepository(
    private val firestore: FirebaseFirestore,
    private val userId: String,
    private val displayName: String
) {
    private val presenceCol = firestore.collection("presence")
    private val roomsCol = firestore.collection("rooms")

    private fun requireOwnerUid(): String {
        val uid = Firebase.auth.currentUser?.uid
        check(!uid.isNullOrBlank() && uid == userId) { "Usuário não autenticado." }
        return uid
    }

    suspend fun setPresenceOnline(regionCode: String): Result<Unit> = runCatchingSafe {
        val uid = requireOwnerUid()
        val safeName = displayName.trim().ifBlank { "Piloto" }.take(32)
        val ref = presenceCol.document(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "region" to regionCode,
                    "online" to true,
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "region" to regionCode,
                    "online" to true,
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun setPresenceOffline(): Result<Unit> = runCatchingSafe {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) return@runCatchingSafe
        val ref = presenceCol.document(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "online" to false,
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeOnlinePresence(onError: (String) -> Unit): Flow<OnlinePresenceStats> {
        return presenceCol
            .whereEqualTo("online", true)
            .snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.LIST, presenceCol.path)
                onError("Falha ao consultar jogadores online.")
            }
            .map { query ->
                val counts = mutableMapOf<String, Int>()
                val names = mutableListOf<String>()
                for (doc in query.documents) {
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                    val online = (data["online"] as? Boolean) == true
                    if (!online) continue
                    val region = (data["region"] as? String) ?: GameServerRegion.BR.code
                    counts[region] = (counts[region] ?: 0) + 1
                    val name = (data["displayName"] as? String)?.trim().orEmpty()
                    if (name.isNotEmpty() && names.size < 8) names.add(name)
                }
                OnlinePresenceStats(
                    totalOnline = counts.values.sum(),
                    byRegion = counts,
                    activePlayers = names
                )
            }
    }

    suspend fun createRoom(
        regionCode: String,
        trackId: String,
        laps: Int,
        carId: String,
        paintId: String
    ): Result<String> = runCatchingSafe {
        val uid = requireOwnerUid()
        val roomCode = generateRoomCode()
        val safeName = displayName.trim().ifBlank { "Piloto" }.take(32)
        val hostTelemetry = RacerTelemetry(
            uid = uid,
            displayName = safeName,
            carId = carId,
            paintId = paintId,
            ready = true
        )
        roomsCol.document(roomCode).set(
            mapOf(
                "roomCode" to roomCode,
                "region" to regionCode,
                "trackId" to trackId,
                "laps" to laps.coerceIn(1, 5),
                "status" to "WAITING",
                "hostUid" to uid,
                "hostName" to safeName,
                "memberUids" to listOf(uid),
                "hostState" to telemetryToMap(hostTelemetry),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        roomCode
    }

    suspend fun joinRoom(
        rawCode: String,
        carId: String,
        paintId: String
    ): Result<OnlineRoomData> = runCatchingSafe {
        val uid = requireOwnerUid()
        val code = rawCode.trim().uppercase()
        require(code.matches(Regex("^[A-Z0-9]{6}$"))) { "Código da sala deve ter 6 caracteres." }
        val safeName = displayName.trim().ifBlank { "Piloto" }.take(32)
        val ref = roomsCol.document(code)

        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            check(snap.exists()) { "Sala $code não encontrada." }
            val hostUid = snap.getString("hostUid").orEmpty()
            val guestUid = snap.getString("guestUid")
            val status = snap.getString("status") ?: "WAITING"
            check(hostUid != uid) { "Você já é o anfitrião desta sala." }
            check(guestUid == null || guestUid == uid) { "Esta sala já está cheia." }
            check(status == "WAITING") { "Esta corrida já começou." }

            val guestTelemetry = RacerTelemetry(
                uid = uid,
                displayName = safeName,
                carId = carId,
                paintId = paintId,
                ready = false
            )
            tx.update(
                ref,
                mapOf(
                    "guestUid" to uid,
                    "guestName" to safeName,
                    "memberUids" to listOf(hostUid, uid),
                    "guestState" to telemetryToMap(guestTelemetry),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            readRoomFromSnapshot(snap)?.copy(
                guestUid = uid,
                guestName = safeName,
                memberUids = listOf(hostUid, uid),
                guestState = guestTelemetry
            ) ?: error("Falha ao ler sala.")
        }.await()
    }

    fun observeRoom(roomCode: String, onError: (String) -> Unit): Flow<OnlineRoomData?> {
        val ref = roomsCol.document(roomCode)
        return ref.snapshots(MetadataChanges.EXCLUDE)
            .catch { cause ->
                if (cause is CancellationException) throw cause
                logFirestoreError((cause as? Exception) ?: Exception(cause), OperationType.GET, ref.path)
                onError("Conexão com a sala perdida.")
            }
            .map { snap -> if (snap.exists()) readRoomFromSnapshot(snap) else null }
    }

    suspend fun updateLobbyConfig(roomCode: String, trackId: String, laps: Int): Result<Unit> = runCatchingSafe {
        requireOwnerUid()
        roomsCol.document(roomCode).update(
            mapOf(
                "trackId" to trackId,
                "laps" to laps.coerceIn(1, 5),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setReadyState(roomCode: String, isHost: Boolean, telemetry: RacerTelemetry): Result<Unit> =
        runCatchingSafe {
            requireOwnerUid()
            val field = if (isHost) "hostState" else "guestState"
            roomsCol.document(roomCode).update(
                mapOf(
                    field to telemetryToMap(telemetry),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun startRoomRace(roomCode: String): Result<Unit> = runCatchingSafe {
        requireOwnerUid()
        roomsCol.document(roomCode).update(
            mapOf(
                "status" to "RACING",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun pushTelemetry(roomCode: String, isHost: Boolean, telemetry: RacerTelemetry): Result<Unit> =
        runCatchingSafe {
            requireOwnerUid()
            val field = if (isHost) "hostState" else "guestState"
            roomsCol.document(roomCode).update(
                mapOf(
                    field to telemetryToMap(telemetry),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun finishRoom(roomCode: String, winnerUid: String, isHost: Boolean, telemetry: RacerTelemetry): Result<Unit> =
        runCatchingSafe {
            requireOwnerUid()
            val field = if (isHost) "hostState" else "guestState"
            val ref = roomsCol.document(roomCode)
            firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val currentWinner = snap.getString("winnerUid")
                val updates = mutableMapOf<String, Any>(
                    field to telemetryToMap(telemetry.copy(finished = true)),
                    "status" to "FINISHED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (currentWinner.isNullOrBlank()) {
                    updates["winnerUid"] = winnerUid
                }
                tx.update(ref, updates)
            }.await()
        }

    suspend fun leaveOrCloseRoom(roomCode: String, isHost: Boolean): Result<Unit> = runCatchingSafe {
        val uid = Firebase.auth.currentUser?.uid ?: return@runCatchingSafe
        val ref = roomsCol.document(roomCode)
        if (isHost) {
            ref.delete().await()
        } else {
            firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val hostUid = snap.getString("hostUid") ?: return@runTransaction
                if (snap.getString("guestUid") == uid) {
                    tx.update(
                        ref,
                        mapOf(
                            "guestUid" to FieldValue.delete(),
                            "guestName" to FieldValue.delete(),
                            "guestState" to FieldValue.delete(),
                            "memberUids" to listOf(hostUid),
                            "status" to "WAITING",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }
    }

    private fun telemetryToMap(t: RacerTelemetry): Map<String, Any> = mapOf(
        "uid" to t.uid,
        "displayName" to t.displayName.take(32),
        "carId" to t.carId,
        "paintId" to t.paintId,
        "splineDist" to t.splineDist.toDouble(),
        "lateral" to t.lateral.toDouble(),
        "speed" to t.speed.toDouble(),
        "slipAngle" to t.slipAngle.toDouble(),
        "bodyRoll" to t.bodyRoll.toDouble(),
        "lap" to t.lap,
        "totalProgress" to t.totalProgress.toDouble(),
        "nitroActive" to t.nitroActive,
        "drifting" to t.drifting,
        "finished" to t.finished,
        "finishTimeMs" to t.finishTimeMs,
        "ready" to t.ready
    )

    @Suppress("UNCHECKED_CAST")
    private fun mapToTelemetry(raw: Any?): RacerTelemetry? {
        val m = raw as? Map<String, Any?> ?: return null
        return RacerTelemetry(
            uid = (m["uid"] as? String).orEmpty(),
            displayName = (m["displayName"] as? String) ?: "Piloto",
            carId = (m["carId"] as? String) ?: "strada_gt",
            paintId = (m["paintId"] as? String) ?: "coral",
            splineDist = (m["splineDist"] as? Number)?.toFloat() ?: 0f,
            lateral = (m["lateral"] as? Number)?.toFloat() ?: 0f,
            speed = (m["speed"] as? Number)?.toFloat() ?: 0f,
            slipAngle = (m["slipAngle"] as? Number)?.toFloat() ?: 0f,
            bodyRoll = (m["bodyRoll"] as? Number)?.toFloat() ?: 0f,
            lap = (m["lap"] as? Number)?.toInt() ?: 1,
            totalProgress = (m["totalProgress"] as? Number)?.toFloat() ?: 0f,
            nitroActive = (m["nitroActive"] as? Boolean) ?: false,
            drifting = (m["drifting"] as? Boolean) ?: false,
            finished = (m["finished"] as? Boolean) ?: false,
            finishTimeMs = (m["finishTimeMs"] as? Number)?.toLong() ?: 0L,
            ready = (m["ready"] as? Boolean) ?: false
        )
    }

    private fun readRoomFromSnapshot(snap: DocumentSnapshot): OnlineRoomData? {
        val d = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val members = (d["memberUids"] as? List<*>)?.filterIsInstance<String>().orEmpty()
        return OnlineRoomData(
            roomCode = (d["roomCode"] as? String) ?: snap.id,
            region = (d["region"] as? String) ?: GameServerRegion.BR.code,
            trackId = (d["trackId"] as? String) ?: "ponte_atlantica",
            laps = ((d["laps"] as? Number)?.toInt() ?: 3).coerceIn(1, 5),
            status = (d["status"] as? String) ?: "WAITING",
            hostUid = (d["hostUid"] as? String).orEmpty(),
            hostName = (d["hostName"] as? String) ?: "Host",
            guestUid = d["guestUid"] as? String,
            guestName = d["guestName"] as? String,
            winnerUid = d["winnerUid"] as? String,
            hostState = mapToTelemetry(d["hostState"]) ?: RacerTelemetry(),
            guestState = mapToTelemetry(d["guestState"]),
            memberUids = members
        )
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    private suspend fun <T> runCatchingSafe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.WRITE, "online")
        Result.failure(e)
    }
}
