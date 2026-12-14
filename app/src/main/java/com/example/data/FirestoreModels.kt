package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Bayani Runner",
    val coins: Long = 0L,
    val highScore: Long = 0L,
    val bestDistanceMeters: Long = 0L,
    val totalRuns: Long = 0L,
    val bossesDefeated: Long = 0L,
    val selectedHeroId: String = "rizal",
    val selectedCostumeId: String = "default",
    val unlockedHeroes: List<String> = listOf("rizal"),
    val unlockedCostumes: List<String> = listOf("default"),
    val unlockedAchievements: List<String> = emptyList(),
    val discoveredEasterEggs: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String, cleanName: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to cleanName.take(60).ifBlank { "Bayani Runner" },
        "coins" to coins.coerceIn(0L, 10_000_000L),
        "highScore" to highScore.coerceIn(0L, 100_000_000L),
        "bestDistanceMeters" to bestDistanceMeters.coerceIn(0L, 10_000_000L),
        "totalRuns" to totalRuns.coerceIn(0L, 1_000_000L),
        "bossesDefeated" to bossesDefeated.coerceIn(0L, 100_000L),
        "selectedHeroId" to selectedHeroId.take(32).ifBlank { "rizal" },
        "selectedCostumeId" to selectedCostumeId.take(32).ifBlank { "default" },
        "unlockedHeroes" to unlockedHeroes.take(10),
        "unlockedCostumes" to unlockedCostumes.take(16),
        "unlockedAchievements" to unlockedAchievements.take(30),
        "discoveredEasterEggs" to discoveredEasterEggs.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class GameRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heroId: String = "rizal",
    val costumeId: String = "default",
    val locationId: String = "intramuros",
    val score: Long = 0L,
    val distanceMeters: Long = 0L,
    val coinsCollected: Long = 0L,
    val bossDefeated: Boolean = false,
    val easterEggsFound: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "heroId" to heroId.take(32).ifBlank { "rizal" },
        "costumeId" to costumeId.take(32).ifBlank { "default" },
        "locationId" to locationId.take(40).ifBlank { "intramuros" },
        "score" to score.coerceIn(0L, 100_000_000L),
        "distanceMeters" to distanceMeters.coerceIn(0L, 10_000_000L),
        "coinsCollected" to coinsCollected.coerceIn(0L, 1_000_000L),
        "bossDefeated" to bossDefeated,
        "easterEggsFound" to easterEggsFound.coerceIn(0L, 20L),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
