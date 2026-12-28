package com.example.game.cloud

import com.example.game.core.WorldSnapshot
import com.example.game.persistence.WorldSnapshotCodec
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private val VALID_SLOTS = setOf("solo_slot_1", "solo_slot_2", "solo_slot_3")

class AfterfallCloudRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Autenticação Google necessária para usar a nuvem.")

    private fun cloudSaveRef(uid: String, slotId: String) =
        firestore.collection("users").document(uid).collection("cloud_saves").document(slotId)

    private fun leaderboardRef(uid: String) =
        firestore.collection("leaderboard").document(uid)

    fun observeCloudSaves(): Flow<List<CloudWorldSaveDto>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$uid/cloud_saves"
        val registration = firestore.collection("users").document(uid).collection("cloud_saves")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path, auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CloudWorldSaveDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntryDto>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "leaderboard"
        val registration = firestore.collection("leaderboard")
            .orderBy("bestDay", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path, auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(LeaderboardEntryDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun uploadSave(slotId: String, snapshot: WorldSnapshot): Result<Unit> {
        if (slotId !in VALID_SLOTS) {
            return Result.failure(IllegalArgumentException("Slot inválido: $slotId"))
        }
        val path = "users/${auth.currentUser?.uid ?: "anon"}/cloud_saves/$slotId"
        return try {
            val uid = requireUserId()
            val payloadJson = WorldSnapshotCodec.encode(snapshot.copy(slotId = slotId))
            if (payloadJson.length > 440_000) {
                return Result.failure(IllegalStateException("Save excedeu o limite de tamanho da nuvem."))
            }
            val ref = cloudSaveRef(uid, slotId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "seed" to snapshot.seed,
                        "gameDay" to snapshot.gameDay.coerceIn(1, 100000),
                        "timeOfDayHours" to snapshot.timeOfDayHours.toDouble().coerceIn(0.0, 24.0),
                        "hardcoreMode" to snapshot.isHardcore,
                        "killsCount" to snapshot.killsCount.coerceIn(0, 1000000),
                        "resourcesGatheredCount" to snapshot.resourcesGatheredCount.coerceIn(0, 10000000),
                        "payloadJson" to payloadJson,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "slotId" to slotId,
                        "seed" to snapshot.seed,
                        "gameDay" to snapshot.gameDay.coerceIn(1, 100000),
                        "timeOfDayHours" to snapshot.timeOfDayHours.toDouble().coerceIn(0.0, 24.0),
                        "hardcoreMode" to snapshot.isHardcore,
                        "killsCount" to snapshot.killsCount.coerceIn(0, 1000000),
                        "resourcesGatheredCount" to snapshot.resourcesGatheredCount.coerceIn(0, 10000000),
                        "payloadJson" to payloadJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun downloadSave(slotId: String): Result<CloudWorldSaveDto?> {
        if (slotId !in VALID_SLOTS) {
            return Result.failure(IllegalArgumentException("Slot inválido: $slotId"))
        }
        val path = "users/${auth.currentUser?.uid ?: "anon"}/cloud_saves/$slotId"
        return try {
            val uid = requireUserId()
            val doc = cloudSaveRef(uid, slotId).get().await()
            if (!doc.exists()) return Result.success(null)
            Result.success(doc.toObject(CloudWorldSaveDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudSave(slotId: String): Result<Unit> {
        if (slotId !in VALID_SLOTS) return Result.failure(IllegalArgumentException("Slot inválido"))
        val path = "users/${auth.currentUser?.uid ?: "anon"}/cloud_saves/$slotId"
        return try {
            val uid = requireUserId()
            cloudSaveRef(uid, slotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun publishScore(
        displayName: String,
        bestDay: Int,
        killsCount: Int,
        questsClaimed: Int,
        reputation: Int,
        hardcoreRun: Boolean,
        weekKey: String = "",
        weeklyScore: Int = 0,
        badges: Set<String> = emptySet(),
    ): Result<Unit> {
        val path = "leaderboard/${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifEmpty { "Sobrevivente" }.take(40)
            val safeDay = bestDay.coerceIn(1, 100000)
            val safeKills = killsCount.coerceIn(0, 1000000)
            val safeQuests = questsClaimed.coerceIn(0, 500)
            val safeRep = reputation.coerceIn(0, 100)
            val safeWeekKey = weekKey.takeIf { it.matches(Regex("^[0-9]{4}-W[0-9]{2}$")) }
            val safeWeeklyScore = weeklyScore.coerceIn(0, 100000)
            val safeBadges = badges
                .filter { it in com.example.game.core.BadgeDef.validIds }
                .take(12)
            val ref = leaderboardRef(uid)
            val existing = ref.get().await()
            if (existing.exists()) {
                val prevDay = existing.getLong("bestDay")?.toInt() ?: 1
                val prevKills = existing.getLong("killsCount")?.toInt() ?: 0
                val prevQuests = existing.getLong("questsClaimed")?.toInt() ?: 0
                val prevRep = existing.getLong("reputation")?.toInt() ?: 0
                val prevWeek = existing.getString("weekKey") ?: ""
                val prevWeeklyScore = existing.getLong("weeklyScore")?.toInt() ?: 0
                val prevBadges = (existing.get("badges") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it in com.example.game.core.BadgeDef.validIds }
                    .orEmpty()
                val mergedBadges = (prevBadges + safeBadges).distinct().take(12)
                val mergedWeeklyScore = if (safeWeekKey != null && safeWeekKey == prevWeek) {
                    maxOf(prevWeeklyScore, safeWeeklyScore)
                } else {
                    safeWeeklyScore
                }
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "bestDay" to maxOf(prevDay, safeDay),
                    "killsCount" to maxOf(prevKills, safeKills),
                    "questsClaimed" to maxOf(prevQuests, safeQuests),
                    "reputation" to maxOf(prevRep, safeRep),
                    "hardcoreRun" to hardcoreRun,
                    "weeklyScore" to mergedWeeklyScore,
                    "badges" to mergedBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safeWeekKey != null) updates["weekKey"] = safeWeekKey
                ref.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bestDay" to safeDay,
                    "killsCount" to safeKills,
                    "questsClaimed" to safeQuests,
                    "reputation" to safeRep,
                    "hardcoreRun" to hardcoreRun,
                    "weeklyScore" to safeWeeklyScore,
                    "badges" to safeBadges,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safeWeekKey != null) payload["weekKey"] = safeWeekKey
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }
}
