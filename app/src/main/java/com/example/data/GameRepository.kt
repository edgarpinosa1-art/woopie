package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentRuns(userId: String): Flow<List<GameRun>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayName: String?): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val initial = PlayerProfile(
                    userId = verifiedUid,
                    displayName = (displayName ?: auth.currentUser?.displayName ?: "Bayani Runner")
                        .take(60)
                        .ifBlank { "Bayani Runner" },
                    coins = 60L, // Starter Barya so players can try a power-up/costume right away
                    unlockedHeroes = listOf("rizal"),
                    unlockedCostumes = listOf("default")
                )
                docRef.set(initial.toCreateMap(verifiedUid, initial.displayName)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordRunResult(
        currentProfile: PlayerProfile,
        heroId: String,
        costumeId: String,
        locationId: String,
        score: Long,
        distanceMeters: Long,
        coinsCollected: Long,
        bossDefeated: Boolean,
        newEasterEggs: Set<String>
    ): Result<List<String>> {
        val uid = auth.currentUser?.uid
        val userPath = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val mergedEggs = (currentProfile.discoveredEasterEggs + newEasterEggs)
                .distinct()
                .take(20)
            val newBossCount = (currentProfile.bossesDefeated + if (bossDefeated) 1L else 0L)
                .coerceAtMost(100_000L)
            val preliminaryCoins = (currentProfile.coins + coinsCollected)
                .coerceIn(0L, 10_000_000L)
            val newHighScore = maxOf(currentProfile.highScore, score).coerceAtMost(100_000_000L)
            val newBestDist = maxOf(currentProfile.bestDistanceMeters, distanceMeters)
                .coerceAtMost(10_000_000L)
            val newTotalRuns = (currentProfile.totalRuns + 1L).coerceAtMost(1_000_000L)

            val candidateAchievements = currentProfile.unlockedAchievements.toMutableList()
            val newlyUnlocked = mutableListOf<String>()
            fun grant(id: String) {
                if (id !in candidateAchievements && candidateAchievements.size < 30) {
                    candidateAchievements.add(id)
                    newlyUnlocked.add(id)
                }
            }

            grant("first_run")
            if (preliminaryCoins >= 100L) grant("barya_collector")
            if (currentProfile.unlockedCostumes.size > 1) grant("katipunero_drip")
            if (newBossCount >= 1L) grant("boss_buster")
            if (mergedEggs.size >= 2) grant("easter_hunter")
            if (distanceMeters >= 600L) grant("marathon_bayani")

            val achievementBonus = newlyUnlocked.sumOf { achId ->
                GameCatalog.achievements.firstOrNull { it.id == achId }?.rewardCoins?.toLong() ?: 0L
            }
            val finalCoins = (preliminaryCoins + achievementBonus).coerceIn(0L, 10_000_000L)

            val userRef = db.collection("users").document(verifiedUid)
            userRef.update(
                mapOf(
                    "coins" to finalCoins,
                    "highScore" to newHighScore,
                    "bestDistanceMeters" to newBestDist,
                    "totalRuns" to newTotalRuns,
                    "bossesDefeated" to newBossCount,
                    "unlockedAchievements" to candidateAchievements.take(30),
                    "discoveredEasterEggs" to mergedEggs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val runRef = userRef.collection("runs").document()
            val run = GameRun(
                userId = verifiedUid,
                heroId = heroId,
                costumeId = costumeId,
                locationId = locationId,
                score = score,
                distanceMeters = distanceMeters,
                coinsCollected = coinsCollected,
                bossDefeated = bossDefeated,
                easterEggsFound = newEasterEggs.size.toLong()
            )
            runRef.set(run.toCreateMap(verifiedUid)).await()

            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun selectOrUnlockHero(
        currentProfile: PlayerProfile,
        hero: HeroDefinition
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val alreadyUnlocked = hero.id in currentProfile.unlockedHeroes
            val remainingCoins = if (alreadyUnlocked) {
                currentProfile.coins
            } else {
                require(currentProfile.coins >= hero.costCoins) {
                    "Kulang ang Barya! Kailangan ng ${hero.costCoins} Barya."
                }
                (currentProfile.coins - hero.costCoins).coerceAtLeast(0L)
            }
            val updatedHeroes = if (alreadyUnlocked) {
                currentProfile.unlockedHeroes
            } else {
                (currentProfile.unlockedHeroes + hero.id).distinct().take(10)
            }

            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "coins" to remainingCoins,
                    "selectedHeroId" to hero.id,
                    "selectedCostumeId" to currentProfile.selectedCostumeId,
                    "unlockedHeroes" to updatedHeroes,
                    "unlockedCostumes" to currentProfile.unlockedCostumes,
                    "unlockedAchievements" to currentProfile.unlockedAchievements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectOrUnlockCostume(
        currentProfile: PlayerProfile,
        costume: CostumeDefinition
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val alreadyUnlocked = costume.id in currentProfile.unlockedCostumes
            val remainingCoins = if (alreadyUnlocked) {
                currentProfile.coins
            } else {
                require(currentProfile.coins >= costume.costCoins) {
                    "Kulang ang Barya! Kailangan ng ${costume.costCoins} Barya."
                }
                (currentProfile.coins - costume.costCoins).coerceAtLeast(0L)
            }
            val updatedCostumes = if (alreadyUnlocked) {
                currentProfile.unlockedCostumes
            } else {
                (currentProfile.unlockedCostumes + costume.id).distinct().take(16)
            }
            val updatedAchievements = if (
                updatedCostumes.size > 1 &&
                "katipunero_drip" !in currentProfile.unlockedAchievements &&
                currentProfile.unlockedAchievements.size < 30
            ) {
                currentProfile.unlockedAchievements + "katipunero_drip"
            } else {
                currentProfile.unlockedAchievements
            }

            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "coins" to remainingCoins,
                    "selectedHeroId" to currentProfile.selectedHeroId,
                    "selectedCostumeId" to costume.id,
                    "unlockedHeroes" to currentProfile.unlockedHeroes,
                    "unlockedCostumes" to updatedCostumes,
                    "unlockedAchievements" to updatedAchievements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
