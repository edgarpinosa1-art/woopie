package com.example.game

import com.example.data.PowerUpType

enum class ObstacleType(
    val label: String,
    val dodgeHint: String // "JUMP", "SLIDE", "LANE"
) {
    TANOD("Tanod Patrol", "LANE"),
    KARITON("Kariton", "JUMP"),
    BARRICADE("Barangay Barricade", "JUMP"),
    JEEPNEY_ARCH("Jeepney Banner", "SLIDE"),
    POTHOLE("Lubak!", "JUMP"),
    BOSS_CRATE("Kontrabida Crate", "LANE")
}

enum class CollectibleKind {
    BARYA,
    TSINELAS,
    SORBETES,
    TAHO,
    CONTIS,
    GOLDEN_JEEP_EGG
}

data class RunnerObstacle(
    val id: Long,
    val lane: Int, // 0 = left, 1 = center, 2 = right
    val zProgress: Float, // 0f (far horizon) -> 1f (player line) -> 1.2f (past)
    val type: ObstacleType,
    val hitHandled: Boolean = false
)

data class RunnerCollectible(
    val id: Long,
    val lane: Int,
    val zProgress: Float,
    val kind: CollectibleKind,
    val collected: Boolean = false
)

data class TsinelasProjectile(
    val id: Long,
    val lane: Int,
    val zProgress: Float // starts at 0.92f (player) -> 0.10f (horizon/boss)
)

data class FloatingBanner(
    val text: String,
    val isAlert: Boolean = false,
    val remainingSec: Float = 2.6f
)

data class RunSummary(
    val score: Long,
    val distanceMeters: Long,
    val coinsCollected: Long,
    val bossDefeated: Boolean,
    val locationId: String,
    val discoveredEggs: Set<String>,
    val newlyUnlockedAchievements: List<String>,
    val finalIdiom: String
)

data class RunnerHudState(
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val score: Long = 0L,
    val distanceMeters: Long = 0L,
    val coinsCollected: Long = 0L,
    val hearts: Int = 3,
    val currentLocationId: String = "intramuros",
    val activePowerUps: Map<PowerUpType, Float> = emptyMap(),
    val bossActive: Boolean = false,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 6,
    val bossesDefeatedInRun: Int = 0,
    val banner: FloatingBanner? = null,
    val singAlongLyric: String = "",
    val discoveredEggs: Set<String> = emptySet(),
    val powerUpsCollectedCount: Int = 0
)
