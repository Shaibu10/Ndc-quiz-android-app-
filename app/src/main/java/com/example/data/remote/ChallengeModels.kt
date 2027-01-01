package com.example.data.remote

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object ChallengeGameType {
    const val CONSTITUENCY_CLASH = "CONSTITUENCY_CLASH"
    const val TIMELINE_BUILDER = "TIMELINE_BUILDER"

    fun displayName(type: String): String = when (type) {
        TIMELINE_BUILDER -> "Timeline Builder"
        else -> "Constituency Clash"
    }

    fun shortLabel(type: String): String = when (type) {
        TIMELINE_BUILDER -> "TIMELINE"
        else -> "CLASH"
    }
}

data class TimelineMilestone(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String = "",
    val yearLabel: String = "",
    val orderIndex: Int = 0,
    val hint: String = ""
)

data class ChallengeEntity(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val gameType: String = ChallengeGameType.CONSTITUENCY_CLASH,
    val prizeText: String = "",
    val sponsorName: String = "",
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val durationSeconds: Int = 90,
    val maxAttempts: Int = 3, // 0 = unlimited
    val quizId: String = "", // blank = mix questions from all quizzes
    val timelineItems: List<TimelineMilestone> = emptyList(),
    val active: Boolean = true,
    val finalized: Boolean = false,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isLive(now: Long = System.currentTimeMillis()): Boolean =
        active && !finalized && now in startTimeMillis..endTimeMillis

    fun isUpcoming(now: Long = System.currentTimeMillis()): Boolean =
        active && !finalized && now < startTimeMillis

    fun isClosed(now: Long = System.currentTimeMillis()): Boolean =
        finalized || now > endTimeMillis
}

data class ChallengeEntry(
    val id: String = "",
    val challengeId: String = "",
    val userId: String = "",
    val userFullName: String = "",
    val region: String = "",
    val constituency: String = "",
    val gameType: String = ChallengeGameType.CONSTITUENCY_CLASH,
    val score: Int = 0,
    val correctCount: Int = 0,
    val totalItems: Int = 0,
    val maxStreak: Int = 0,
    val timeUsedSeconds: Int = 0,
    val submittedAt: Long = System.currentTimeMillis()
)

data class ChallengeWinner(
    val id: String = "",
    val challengeId: String = "",
    val challengeTitle: String = "",
    val gameType: String = ChallengeGameType.CONSTITUENCY_CLASH,
    val rank: Int = 1,
    val userId: String = "",
    val userFullName: String = "",
    val region: String = "",
    val constituency: String = "",
    val score: Int = 0,
    val prizeText: String = "",
    val awardedAt: Long = System.currentTimeMillis(),
    val announcedBy: String = ""
)

data class RegionStanding(
    val region: String,
    val totalPoints: Int,
    val entryCount: Int,
    val topConstituency: String
)

object ChallengeCloudStore {
    private suspend fun <T> Task<T>.awaitSafe(): T? = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (!cont.isActive) return@addOnCompleteListener
            if (task.isSuccessful) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: RuntimeException("Firestore task failed"))
        }
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun parseTimelineItems(raw: Any?): List<TimelineMilestone> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val title = (map["title"] as? String).orEmpty()
            if (title.isBlank()) return@mapIndexedNotNull null
            TimelineMilestone(
                id = (map["id"] as? String).orEmpty().ifBlank { "m_$idx" },
                title = title,
                yearLabel = (map["yearLabel"] as? String).orEmpty(),
                orderIndex = (map["orderIndex"] as? Number)?.toInt() ?: idx,
                hint = (map["hint"] as? String).orEmpty()
            )
        }.sortedBy { it.orderIndex }
    }

    private fun parseChallenge(id: String, map: Map<String, Any?>): ChallengeEntity = ChallengeEntity(
        id = id,
        title = (map["title"] as? String).orEmpty(),
        description = (map["description"] as? String).orEmpty(),
        gameType = (map["gameType"] as? String).orEmpty().ifBlank { ChallengeGameType.CONSTITUENCY_CLASH },
        prizeText = (map["prizeText"] as? String).orEmpty(),
        sponsorName = (map["sponsorName"] as? String).orEmpty(),
        startTimeMillis = (map["startTimeMillis"] as? Number)?.toLong() ?: 0L,
        endTimeMillis = (map["endTimeMillis"] as? Number)?.toLong() ?: 0L,
        durationSeconds = (map["durationSeconds"] as? Number)?.toInt() ?: 90,
        maxAttempts = (map["maxAttempts"] as? Number)?.toInt() ?: 3,
        quizId = (map["quizId"] as? String).orEmpty(),
        timelineItems = parseTimelineItems(map["timelineItems"]),
        active = (map["active"] as? Boolean) ?: true,
        finalized = (map["finalized"] as? Boolean) ?: false,
        createdBy = (map["createdBy"] as? String).orEmpty(),
        createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L
    )

    fun observeChallenges(): Flow<List<ChallengeEntity>> = flow {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            emit(emptyList())
            return@flow
        }
        val db = FirebaseFirestoreSync.requireDb()
        emitAll(
            db.collection("challenges")
                .orderBy("endTimeMillis", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.documents.map { doc -> parseChallenge(doc.id, doc.data.orEmpty()) } }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
                        handleFirestoreError(fsErr, OperationType.LIST, "challenges")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun getChallengeById(challengeId: String): ChallengeEntity? {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) return null
        return try {
            val doc = FirebaseFirestoreSync.requireDb()
                .collection("challenges")
                .document(challengeId)
                .get()
                .awaitSafe()
            if (doc != null && doc.exists()) parseChallenge(doc.id, doc.data.orEmpty()) else null
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "challenges/$challengeId")
            null
        }
    }

    fun observeAllEntries(): Flow<List<ChallengeEntry>> = flow {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            emit(emptyList())
            return@flow
        }
        val db = FirebaseFirestoreSync.requireDb()
        emitAll(
            db.collection("challenge_entries")
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(500)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        ChallengeEntry(
                            id = doc.id,
                            challengeId = doc.getString("challengeId") ?: "",
                            userId = doc.getString("userId") ?: "",
                            userFullName = doc.getString("userFullName") ?: "",
                            region = doc.getString("region") ?: "",
                            constituency = doc.getString("constituency") ?: "",
                            gameType = doc.getString("gameType") ?: ChallengeGameType.CONSTITUENCY_CLASH,
                            score = doc.getLong("score")?.toInt() ?: 0,
                            correctCount = doc.getLong("correctCount")?.toInt() ?: 0,
                            totalItems = doc.getLong("totalItems")?.toInt() ?: 0,
                            maxStreak = doc.getLong("maxStreak")?.toInt() ?: 0,
                            timeUsedSeconds = doc.getLong("timeUsedSeconds")?.toInt() ?: 0,
                            submittedAt = doc.getLong("submittedAt") ?: 0L
                        )
                    }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
                        handleFirestoreError(fsErr, OperationType.LIST, "challenge_entries")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeWinners(): Flow<List<ChallengeWinner>> = flow {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            emit(emptyList())
            return@flow
        }
        val db = FirebaseFirestoreSync.requireDb()
        emitAll(
            db.collection("challenge_winners")
                .orderBy("awardedAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        ChallengeWinner(
                            id = doc.id,
                            challengeId = doc.getString("challengeId") ?: "",
                            challengeTitle = doc.getString("challengeTitle") ?: "",
                            gameType = doc.getString("gameType") ?: ChallengeGameType.CONSTITUENCY_CLASH,
                            rank = doc.getLong("rank")?.toInt() ?: 1,
                            userId = doc.getString("userId") ?: "",
                            userFullName = doc.getString("userFullName") ?: "",
                            region = doc.getString("region") ?: "",
                            constituency = doc.getString("constituency") ?: "",
                            score = doc.getLong("score")?.toInt() ?: 0,
                            prizeText = doc.getString("prizeText") ?: "",
                            awardedAt = doc.getLong("awardedAt") ?: 0L,
                            announcedBy = doc.getString("announcedBy") ?: ""
                        )
                    }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
                        handleFirestoreError(fsErr, OperationType.LIST, "challenge_winners")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveChallenge(challenge: ChallengeEntity): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Sign in with Google as an Admin to save challenges."))
        }
        val safeId = challenge.id.ifBlank { "chg_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val timelineMaps = challenge.timelineItems.take(12).mapIndexed { idx, item ->
            mapOf(
                "id" to item.id.ifBlank { "m_$idx" }.take(64),
                "title" to item.title.trim().take(200),
                "yearLabel" to item.yearLabel.trim().take(40),
                "orderIndex" to idx,
                "hint" to item.hint.trim().take(240)
            )
        }
        val payload = mapOf(
            "id" to safeId.take(128),
            "title" to challenge.title.trim().take(160),
            "description" to challenge.description.trim().take(1500),
            "gameType" to if (challenge.gameType == ChallengeGameType.TIMELINE_BUILDER) {
                ChallengeGameType.TIMELINE_BUILDER
            } else {
                ChallengeGameType.CONSTITUENCY_CLASH
            },
            "prizeText" to challenge.prizeText.trim().take(200),
            "sponsorName" to challenge.sponsorName.trim().take(160),
            "startTimeMillis" to challenge.startTimeMillis.coerceAtLeast(0L),
            "endTimeMillis" to challenge.endTimeMillis.coerceAtLeast(challenge.startTimeMillis + 60_000L),
            "durationSeconds" to challenge.durationSeconds.coerceIn(15, 600),
            "maxAttempts" to challenge.maxAttempts.coerceIn(0, 100),
            "quizId" to challenge.quizId.trim().take(128),
            "timelineItems" to timelineMaps,
            "active" to challenge.active,
            "finalized" to challenge.finalized,
            "createdBy" to challenge.createdBy.trim().take(128),
            "createdAt" to challenge.createdAt.coerceAtLeast(0L)
        )
        return try {
            FirebaseFirestoreSync.requireDb()
                .collection("challenges")
                .document(safeId)
                .set(payload)
                .awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "challenges/$safeId")
            Result.failure(Exception("Could not save challenge: ${e.localizedMessage ?: "check permissions/connection"}"))
        }
    }

    suspend fun deleteChallenge(challengeId: String): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Sign in with Google as an Admin to delete challenges."))
        }
        return try {
            FirebaseFirestoreSync.requireDb()
                .collection("challenges")
                .document(challengeId)
                .delete()
                .awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "challenges/$challengeId")
            Result.failure(Exception("Could not delete challenge: ${e.localizedMessage ?: "check permissions"}"))
        }
    }

    suspend fun submitEntry(entry: ChallengeEntry): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Please sign in with Google to save your challenge score."))
        }
        val uid = com.google.firebase.Firebase.let {
            try {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            } catch (_: Exception) {
                null
            }
        } ?: return Result.failure(Exception("Authentication session expired. Please sign in again."))

        val safeId = entry.id.ifBlank { "ent_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val payload = mapOf(
            "id" to safeId.take(128),
            "challengeId" to entry.challengeId.take(128),
            "userId" to uid,
            "userFullName" to entry.userFullName.trim().ifBlank { "Player" }.take(120),
            "region" to entry.region.trim().ifBlank { "Unspecified" }.take(80),
            "constituency" to entry.constituency.trim().take(120),
            "gameType" to if (entry.gameType == ChallengeGameType.TIMELINE_BUILDER) {
                ChallengeGameType.TIMELINE_BUILDER
            } else {
                ChallengeGameType.CONSTITUENCY_CLASH
            },
            "score" to entry.score.coerceIn(0, 100_000),
            "correctCount" to entry.correctCount.coerceIn(0, 500),
            "totalItems" to entry.totalItems.coerceIn(0, 500),
            "maxStreak" to entry.maxStreak.coerceIn(0, 500),
            "timeUsedSeconds" to entry.timeUsedSeconds.coerceIn(0, 3_600),
            "submittedAt" to System.currentTimeMillis()
        )
        return try {
            FirebaseFirestoreSync.requireDb()
                .collection("challenge_entries")
                .document(safeId)
                .set(payload)
                .awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "challenge_entries/$safeId")
            Result.failure(Exception("Could not submit score: ${e.localizedMessage ?: "check connection"}"))
        }
    }

    suspend fun finalizeChallengeAndAwardWinners(
        challenge: ChallengeEntity,
        topEntries: List<ChallengeEntry>,
        announcedByName: String
    ): Result<List<ChallengeWinner>> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Sign in with Google as an Admin to finalize winners."))
        }
        val db = FirebaseFirestoreSync.requireDb()
        val now = System.currentTimeMillis()
        val awarded = mutableListOf<ChallengeWinner>()
        return try {
            topEntries.take(3).forEachIndexed { idx, entry ->
                val rank = idx + 1
                val winnerId = "${challenge.id}_rank_$rank".take(128)
                val winner = ChallengeWinner(
                    id = winnerId,
                    challengeId = challenge.id,
                    challengeTitle = challenge.title,
                    gameType = challenge.gameType,
                    rank = rank,
                    userId = entry.userId,
                    userFullName = entry.userFullName,
                    region = entry.region,
                    constituency = entry.constituency,
                    score = entry.score,
                    prizeText = challenge.prizeText.ifBlank { "Official Winner Badge" },
                    awardedAt = now,
                    announcedBy = announcedByName
                )
                val payload = mapOf(
                    "id" to winner.id,
                    "challengeId" to winner.challengeId.take(128),
                    "challengeTitle" to winner.challengeTitle.take(160),
                    "gameType" to winner.gameType,
                    "rank" to winner.rank,
                    "userId" to winner.userId.take(128),
                    "userFullName" to winner.userFullName.take(120),
                    "region" to winner.region.take(80),
                    "constituency" to winner.constituency.take(120),
                    "score" to winner.score.coerceIn(0, 100_000),
                    "prizeText" to winner.prizeText.take(200),
                    "awardedAt" to winner.awardedAt,
                    "announcedBy" to winner.announcedBy.take(120)
                )
                db.collection("challenge_winners").document(winnerId).set(payload).awaitSafe()
                awarded += winner
            }
            val updated = challenge.copy(finalized = true, active = false)
            val saveRes = saveChallenge(updated)
            if (saveRes.isFailure) return Result.failure(saveRes.exceptionOrNull()!!)
            Result.success(awarded)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "challenge_winners/${challenge.id}")
            Result.failure(Exception("Could not finalize winners: ${e.localizedMessage ?: "check permissions"}"))
        }
    }

    /**
     * Ranks unique players within a challenge using each player's BEST entry
     * (highest score first, fastest completion time breaks ties).
     */
    fun rankBestPlayers(entries: List<ChallengeEntry>, challengeId: String? = null): List<ChallengeEntry> {
        val filtered = if (challengeId != null) entries.filter { it.challengeId == challengeId } else entries
        return filtered
            .groupBy { it.userId }
            .values
            .mapNotNull { userEntries ->
                userEntries.sortedWith(
                    compareByDescending<ChallengeEntry> { it.score }
                        .thenBy { it.timeUsedSeconds }
                        .thenBy { it.submittedAt }
                ).firstOrNull()
            }
            .sortedWith(
                compareByDescending<ChallengeEntry> { it.score }
                    .thenBy { it.timeUsedSeconds }
                    .thenBy { it.submittedAt }
            )
    }

    fun computeRegionStandings(entries: List<ChallengeEntry>): List<RegionStanding> {
        return entries
            .filter { it.region.isNotBlank() }
            .groupBy { it.region.trim() }
            .map { (region, regionEntries) ->
                val topConst = regionEntries
                    .filter { it.constituency.isNotBlank() }
                    .groupBy { it.constituency.trim() }
                    .maxByOrNull { (_, list) -> list.sumOf { it.score } }
                    ?.key
                    .orEmpty()
                RegionStanding(
                    region = region,
                    totalPoints = regionEntries.sumOf { it.score },
                    entryCount = regionEntries.size,
                    topConstituency = topConst
                )
            }
            .sortedByDescending { it.totalPoints }
    }
}

fun formatChallengeCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = targetMillis - nowMillis
    if (diff <= 0L) return "Ended"
    val totalMinutes = diff / 60_000L
    val days = totalMinutes / (60 * 24)
    val hours = (totalMinutes % (60 * 24)) / 60
    val minutes = totalMinutes % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes.coerceAtLeast(1)}m"
    }
}
