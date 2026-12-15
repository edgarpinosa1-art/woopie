package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PinoyAudioEngine
import com.example.data.GameCatalog
import com.example.data.PlayerProfile
import com.example.data.PowerUpType
import com.example.game.CollectibleKind
import com.example.game.FloatingBanner
import com.example.game.ObstacleType
import com.example.game.RunSummary
import com.example.game.RunnerCanvas
import com.example.game.RunnerCollectible
import com.example.game.RunnerHudState
import com.example.game.RunnerObstacle
import com.example.game.TsinelasProjectile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(
    profile: PlayerProfile,
    audioEngine: PinoyAudioEngine,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onSaveRun: suspend (
        heroId: String,
        costumeId: String,
        locationId: String,
        score: Long,
        distanceMeters: Long,
        coinsCollected: Long,
        bossDefeated: Boolean,
        discoveredEggs: Set<String>
    ) -> List<String>,
    onExitGame: () -> Unit
) {
    val hero = remember(profile.selectedHeroId) { GameCatalog.heroById(profile.selectedHeroId) }
    val costume = remember(profile.selectedCostumeId) { GameCatalog.costumeById(profile.selectedCostumeId) }
    val scope = rememberCoroutineScope()

    var runIdCounter by remember { mutableIntStateOf(0) }
    var targetLane by remember { mutableIntStateOf(1) }
    var playerLaneFloat by remember { mutableFloatStateOf(1f) }
    var jumpPhase by remember { mutableFloatStateOf(0f) } // 0 = ground, >0..1 = jumping
    var slideTimer by remember { mutableFloatStateOf(0f) }
    var runCycle by remember { mutableFloatStateOf(0f) }
    var scrollOffset by remember { mutableFloatStateOf(0f) }

    var obstacles by remember { mutableStateOf<List<RunnerObstacle>>(emptyList()) }
    var collectibles by remember { mutableStateOf<List<RunnerCollectible>>(emptyList()) }
    var projectiles by remember { mutableStateOf<List<TsinelasProjectile>>(emptyList()) }

    var bossLaneFloat by remember { mutableFloatStateOf(1f) }
    var hud by remember {
        mutableStateOf(
            RunnerHudState(
                currentLocationId = GameCatalog.locations.random().id,
                singAlongLyric = GameCatalog.opm90sSingAlongLyrics.first()
            )
        )
    }
    var runSummary by remember { mutableStateOf<RunSummary?>(null) }

    BackHandler {
        if (runSummary != null) {
            onExitGame()
        } else {
            hud = hud.copy(isPaused = !hud.isPaused)
        }
    }

    // Manage Rondalla music while playing
    DisposableEffect(musicEnabled, hud.isPaused, hud.isGameOver) {
        if (musicEnabled && !hud.isPaused && !hud.isGameOver) {
            audioEngine.startRondallaMusic()
        } else {
            audioEngine.stopRondallaMusic()
        }
        onDispose {
            audioEngine.stopRondallaMusic()
        }
    }

    // Helper Actions
    fun moveLeft() {
        if (!hud.isPaused && !hud.isGameOver) {
            targetLane = (targetLane - 1).coerceAtLeast(0)
        }
    }

    fun moveRight() {
        if (!hud.isPaused && !hud.isGameOver) {
            targetLane = (targetLane + 1).coerceAtMost(2)
        }
    }

    fun triggerJump() {
        if (!hud.isPaused && !hud.isGameOver && jumpPhase <= 0f) {
            jumpPhase = 0.01f
            slideTimer = 0f
            audioEngine.playJumpSfx()
        }
    }

    fun triggerSlide() {
        if (!hud.isPaused && !hud.isGameOver) {
            slideTimer = 0.65f
            if (jumpPhase > 0f) jumpPhase = 0f
            audioEngine.playSlideSfx()
        }
    }

    fun resetRun() {
        targetLane = 1
        playerLaneFloat = 1f
        jumpPhase = 0f
        slideTimer = 0f
        obstacles = emptyList()
        collectibles = emptyList()
        projectiles = emptyList()
        runSummary = null
        val startPowerUps = buildMap {
            if (hero.startsWithShield) put(PowerUpType.CONTIS, PowerUpType.CONTIS.durationSec)
            if (hero.startsWithTsinelas) put(PowerUpType.TSINELAS, PowerUpType.TSINELAS.durationSec)
        }
        val startLoc = GameCatalog.locations.random()
        hud = RunnerHudState(
            currentLocationId = startLoc.id,
            activePowerUps = startPowerUps,
            banner = FloatingBanner("${hero.name}: ${hero.signatureLines.random()}"),
            singAlongLyric = GameCatalog.opm90sSingAlongLyrics.random()
        )
        audioEngine.speakLine(hero.signatureLines.random(), interrupt = true)
        runIdCounter++
    }

    // Initialize first run perks + voice line
    LaunchedEffect(Unit) {
        val startPowerUps = buildMap {
            if (hero.startsWithShield) put(PowerUpType.CONTIS, PowerUpType.CONTIS.durationSec)
            if (hero.startsWithTsinelas) put(PowerUpType.TSINELAS, PowerUpType.TSINELAS.durationSec)
        }
        val intro = hero.signatureLines.random()
        hud = hud.copy(
            activePowerUps = startPowerUps,
            banner = FloatingBanner("${hero.name}: $intro")
        )
        audioEngine.speakLine(intro, interrupt = true)
    }

    // Main 60fps Game Loop
    LaunchedEffect(runIdCounter) {
        var lastNanos = 0L
        var nextEntityId = 1L
        var spawnObsTimer = 0.9f
        var spawnCoinTimer = 0.45f
        var tsinelasThrowTimer = 0.4f
        var bossAttackTimer = 1.6f
        var bossDurationTimer = 0f
        var nextBossDistance = 260f
        var nextLocationSwitchDistance = 200f
        var payoTimer = 7.5f
        var agikTimer = 11f
        var lyricTimer = 6f
        var invulnTimer = 0f
        var distAcc = 0f
        var scoreAcc = 0f

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos

                if (hud.isPaused || hud.isGameOver) return@withFrameNanos

                // Speed modifiers
                val hasTaho = hud.activePowerUps.containsKey(PowerUpType.TAHO)
                val hasSorbetes = hud.activePowerUps.containsKey(PowerUpType.SORBETES)
                val hasTsinelas = hud.activePowerUps.containsKey(PowerUpType.TSINELAS)
                val baseSpeed = 0.56f + (distAcc / 2500f).coerceAtMost(0.35f)
                val worldSpeed = baseSpeed * (if (hasTaho) 1.32f else 1f) * (if (hasSorbetes) 0.82f else 1f)

                runCycle += dt * (if (hasTaho) 1.6f else 1.15f)
                scrollOffset += dt * worldSpeed * 2.4f
                if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

                // Smooth lane interpolation
                playerLaneFloat += (targetLane.toFloat() - playerLaneFloat) * (dt * 15f).coerceAtMost(1f)

                // Jump & Slide physics
                if (jumpPhase > 0f) {
                    jumpPhase += dt * 1.45f
                    if (jumpPhase >= 1f) jumpPhase = 0f
                }
                if (slideTimer > 0f) {
                    slideTimer = (slideTimer - dt).coerceAtLeast(0f)
                }

                // Distance & Score accumulation
                val metersGain = dt * worldSpeed * 28f
                distAcc += metersGain
                val multiplier = hero.scoreMultiplier * (if (hasTaho) 2f else 1f)
                scoreAcc += metersGain * 4.5f * multiplier

                // Power-up countdowns
                val updatedPowerUps = hud.activePowerUps.mapValues { (_, rem) -> rem - dt }
                    .filterValues { it > 0f }

                // Banner countdown
                var nextBanner = hud.banner?.let { b ->
                    val rem = b.remainingSec - dt
                    if (rem > 0f) b.copy(remainingSec = rem) else null
                }

                // Location switching (randomized Pinoy streets!)
                var nextLocationId = hud.currentLocationId
                if (distAcc >= nextLocationSwitchDistance) {
                    nextLocationSwitchDistance += 220f
                    val nextLoc = GameCatalog.locations.filter { it.id != nextLocationId }.random()
                    nextLocationId = nextLoc.id
                    nextBanner = FloatingBanner("Bagong Lugar: ${nextLoc.name}!", isAlert = false)
                }

                // 90s OPM Sing-Along Lyric Ticker
                var nextLyric = hud.singAlongLyric
                lyricTimer -= dt
                if (lyricTimer <= 0f) {
                    lyricTimer = 6.5f
                    nextLyric = GameCatalog.opm90sSingAlongLyrics.random()
                }

                // Artista / Street Payo Voice Lines
                payoTimer -= dt
                if (payoTimer <= 0f) {
                    payoTimer = 9f + Random.nextFloat() * 5f
                    val payo = GameCatalog.artistaPayoLines.random()
                    if (nextBanner == null) nextBanner = FloatingBanner(payo)
                    audioEngine.speakLine(payo)
                }

                // Random Surprise "Agik!" Sound + Easter Egg!
                val foundEggs = hud.discoveredEggs.toMutableSet()
                agikTimer -= dt
                if (agikTimer <= 0f) {
                    agikTimer = 14f + Random.nextFloat() * 10f
                    audioEngine.playAgikSfx()
                    nextBanner = FloatingBanner("AGIK! Biglaang sound effect!", isAlert = true, remainingSec = 2.2f)
                    foundEggs.add("agik_echo")
                }

                // Boss Chase Trigger!
                var bossActive = hud.bossActive
                var bossHp = hud.bossHp
                var bossesDefeated = hud.bossesDefeatedInRun
                if (!bossActive && distAcc >= nextBossDistance) {
                    bossActive = true
                    bossHp = hud.bossMaxHp
                    bossDurationTimer = 18f
                    nextBossDistance += 360f
                    nextBanner = FloatingBanner(
                        "BOSS CHASE! Tamaan ng Tsinelas si Kontrabida!",
                        isAlert = true,
                        remainingSec = 3f
                    )
                    audioEngine.speakLine("Hala! Nandiyan na si Kontrabida Boss! Iwasan ang mga kahon!", interrupt = true)
                }

                if (bossActive) {
                    bossLaneFloat = 1f + sin((runCycle * 1.4f).toDouble()).toFloat() * 0.9f
                    bossDurationTimer -= dt
                    bossAttackTimer -= dt
                    if (bossAttackTimer <= 0f) {
                        bossAttackTimer = 1.15f
                        val attackLane = bossLaneFloat.roundToInt().coerceIn(0, 2)
                        obstacles = obstacles + RunnerObstacle(
                            id = nextEntityId++,
                            lane = attackLane,
                            zProgress = 0.36f,
                            type = ObstacleType.BOSS_CRATE
                        )
                    }
                    // Auto-throw Tsinelas at Boss if player has Tsinelas or every 2.4s in Boss Chase
                    tsinelasThrowTimer -= dt
                    if (tsinelasThrowTimer <= 0f) {
                        tsinelasThrowTimer = if (hasTsinelas) 0.45f else 2.2f
                        projectiles = projectiles + TsinelasProjectile(
                            id = nextEntityId++,
                            lane = targetLane,
                            zProgress = 0.90f
                        )
                        audioEngine.playTsinelasThrowSfx()
                    }
                    if (bossDurationTimer <= 0f) {
                        // Survived the boss chase!
                        bossActive = false
                        bossesDefeated++
                        scoreAcc += 250f
                        foundEggs.add("kalabaw_bell")
                        audioEngine.playBossDefeatedSfx()
                        nextBanner = FloatingBanner("PANALO! Nakatakas kay Kontrabida! +250 pts", isAlert = true)
                    }
                } else if (hasTsinelas) {
                    tsinelasThrowTimer -= dt
                    if (tsinelasThrowTimer <= 0f) {
                        tsinelasThrowTimer = 0.6f
                        projectiles = projectiles + TsinelasProjectile(
                            id = nextEntityId++,
                            lane = targetLane,
                            zProgress = 0.90f
                        )
                        audioEngine.playTsinelasThrowSfx()
                    }
                }

                // Spawn Obstacles
                spawnObsTimer -= dt
                if (spawnObsTimer <= 0f) {
                    spawnObsTimer = (0.85f / worldSpeed).coerceIn(0.65f, 1.45f)
                    val lane = Random.nextInt(3)
                    val type = listOf(
                        ObstacleType.TANOD,
                        ObstacleType.KARITON,
                        ObstacleType.BARRICADE,
                        ObstacleType.JEEPNEY_ARCH,
                        ObstacleType.POTHOLE
                    ).random()
                    obstacles = obstacles + RunnerObstacle(
                        id = nextEntityId++,
                        lane = lane,
                        zProgress = 0.06f,
                        type = type
                    )
                }

                // Spawn Collectibles (Barya, Power-ups, & Rare Golden Jeepney Easter Egg)
                spawnCoinTimer -= dt
                if (spawnCoinTimer <= 0f) {
                    spawnCoinTimer = 0.42f
                    val lane = Random.nextInt(3)
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.03f && !foundEggs.contains("golden_jeep") -> CollectibleKind.GOLDEN_JEEP_EGG
                        roll < 0.14f -> listOf(
                            CollectibleKind.TSINELAS,
                            CollectibleKind.SORBETES,
                            CollectibleKind.TAHO,
                            CollectibleKind.CONTIS
                        ).random()
                        else -> CollectibleKind.BARYA
                    }
                    collectibles = collectibles + RunnerCollectible(
                        id = nextEntityId++,
                        lane = lane,
                        zProgress = 0.06f,
                        kind = kind
                    )
                }

                // Advance Projectiles & Check Projectile Hits
                val remainingObs = mutableListOf<RunnerObstacle>()
                val activeProjectiles = projectiles.map { it.copy(zProgress = it.zProgress - dt * 1.45f) }
                    .filter { it.zProgress > 0.08f }
                    .toMutableList()

                for (obs in obstacles) {
                    val movedObs = obs.copy(zProgress = obs.zProgress + dt * worldSpeed)
                    if (movedObs.zProgress > 1.15f) continue

                    val hitByProj = activeProjectiles.firstOrNull { proj ->
                        proj.lane == movedObs.lane && abs(proj.zProgress - movedObs.zProgress) < 0.11f
                    }
                    if (hitByProj != null) {
                        activeProjectiles.remove(hitByProj)
                        scoreAcc += 40f
                        nextBanner = FloatingBanner("SAPUL ng Tsinelas! +40 pts")
                    } else {
                        remainingObs.add(movedObs)
                    }
                }

                // Check Projectiles hitting Boss
                if (bossActive) {
                    val bossLane = bossLaneFloat.roundToInt().coerceIn(0, 2)
                    val bossHits = activeProjectiles.filter {
                        it.zProgress <= 0.42f && abs(it.lane - bossLane) <= 1
                    }
                    if (bossHits.isNotEmpty()) {
                        activeProjectiles.removeAll(bossHits.toSet())
                        bossHp = (bossHp - bossHits.size).coerceAtLeast(0)
                        scoreAcc += 75f * bossHits.size
                        if (bossHp == 0) {
                            bossActive = false
                            bossesDefeated++
                            scoreAcc += 400f
                            foundEggs.add("kalabaw_bell")
                            audioEngine.playBossDefeatedSfx()
                            nextBanner = FloatingBanner("TALO si Kontrabida Boss! +400 pts!", isAlert = true)
                            audioEngine.speakLine("Panalo tayo! Nakaligtas sa Kontrabida Boss!", interrupt = true)
                        }
                    }
                }

                projectiles = activeProjectiles

                // Player Collision Detection
                val isJumpingHigh = jumpPhase > 0.14f && jumpPhase < 0.86f
                val isSlidingNow = slideTimer > 0f
                var hearts = hud.hearts
                var coinsCollected = hud.coinsCollected
                var powerUpsCount = hud.powerUpsCollectedCount
                val nextPowerUpsMap = updatedPowerUps.toMutableMap()

                // Collectibles check (with Sorbetes magnet!)
                val nextCollectibles = mutableListOf<RunnerCollectible>()
                for (item in collectibles) {
                    val moved = item.copy(zProgress = item.zProgress + dt * worldSpeed)
                    if (moved.zProgress > 1.12f || moved.collected) continue

                    val magnetLane = if (hasSorbetes && moved.zProgress > 0.65f) {
                        targetLane
                    } else {
                        moved.lane
                    }
                    val adjusted = moved.copy(lane = magnetLane)
                    val inPlayerZone = adjusted.zProgress in 0.84f..1.02f && abs(adjusted.lane - playerLaneFloat) < 0.68f
                    if (inPlayerZone) {
                        when (adjusted.kind) {
                            CollectibleKind.BARYA -> {
                                coinsCollected += if (hasTaho) 2L else 1L
                                scoreAcc += if (hasTaho) 20f else 10f
                                audioEngine.playCoinSfx()
                            }
                            CollectibleKind.TSINELAS -> {
                                nextPowerUpsMap[PowerUpType.TSINELAS] = PowerUpType.TSINELAS.durationSec
                                powerUpsCount++
                                audioEngine.playPowerUpSfx()
                                nextBanner = FloatingBanner("TSINELAS POWER! Auto-bato laban sa Tanod!")
                            }
                            CollectibleKind.SORBETES -> {
                                nextPowerUpsMap[PowerUpType.SORBETES] =
                                    PowerUpType.SORBETES.durationSec + hero.magnetBonusSeconds
                                powerUpsCount++
                                audioEngine.playPowerUpSfx()
                                nextBanner = FloatingBanner("SORBETES CHILL! Barya Magnet Active!")
                            }
                            CollectibleKind.TAHO -> {
                                nextPowerUpsMap[PowerUpType.TAHO] = PowerUpType.TAHO.durationSec
                                powerUpsCount++
                                audioEngine.playPowerUpSfx()
                                nextBanner = FloatingBanner("MAINIT NA TAHO! 2x Score + Turbo Bilis!")
                            }
                            CollectibleKind.CONTIS -> {
                                nextPowerUpsMap[PowerUpType.CONTIS] = PowerUpType.CONTIS.durationSec
                                hearts = (hearts + 1).coerceAtMost(3)
                                scoreAcc += 100f
                                powerUpsCount++
                                audioEngine.playPowerUpSfx()
                                nextBanner = FloatingBanner("CONTIS SHIELD! +1 Puso & Golden Armor!")
                            }
                            CollectibleKind.GOLDEN_JEEP_EGG -> {
                                coinsCollected += 35L
                                scoreAcc += 200f
                                foundEggs.add("golden_jeep")
                                audioEngine.playBossDefeatedSfx()
                                nextBanner = FloatingBanner("EASTER EGG! Gintong Jeepney +35 Barya!", isAlert = true)
                            }
                        }
                        if (powerUpsCount >= 3) {
                            foundEggs.add("noli_scroll")
                        }
                    } else {
                        nextCollectibles.add(adjusted)
                    }
                }
                collectibles = nextCollectibles

                // Obstacles collision check
                val finalObstacles = mutableListOf<RunnerObstacle>()
                var gameOverNow = false
                var finalIdiom = ""
                for (obs in remainingObs) {
                    var updatedObs = obs
                    if (!obs.hitHandled && obs.zProgress in 0.86f..1.00f && abs(obs.lane - playerLaneFloat) < 0.56f) {
                        val dodged = when (obs.type.dodgeHint) {
                            "JUMP" -> isJumpingHigh
                            "SLIDE" -> isSlidingNow
                            else -> false
                        }
                        if (!dodged && invulnTimer <= 0f) {
                            updatedObs = obs.copy(hitHandled = true)
                            if (nextPowerUpsMap.containsKey(PowerUpType.CONTIS)) {
                                nextPowerUpsMap.remove(PowerUpType.CONTIS)
                                invulnTimer = 1.2f
                                nextBanner = FloatingBanner("Nasalo ng Contis Shield! Tuloy ang takbo!")
                            } else if (hasTaho) {
                                invulnTimer = 0.8f
                                scoreAcc += 30f
                                nextBanner = FloatingBanner("Wasak ang harang gamit ang Taho Lakas!")
                            } else {
                                hearts -= 1
                                invulnTimer = 1.4f
                                if (hearts <= 0) {
                                    gameOverNow = true
                                    finalIdiom = "Agik! Ginagawa moooh!"
                                    nextBanner = FloatingBanner(finalIdiom, isAlert = true)
                                    audioEngine.playGameOverAgikSfx()
                                } else {
                                    val idiom = GameCatalog.stumbleIdiomLines.random()
                                    nextBanner = FloatingBanner(idiom, isAlert = true)
                                    audioEngine.playStumbleSfx()
                                    audioEngine.speakLine(idiom, interrupt = true)
                                }
                            }
                        }
                    }
                    finalObstacles.add(updatedObs)
                }
                obstacles = finalObstacles

                val finalScore = scoreAcc.toLong()
                val finalDist = distAcc.toLong()

                hud = hud.copy(
                    isGameOver = gameOverNow,
                    score = finalScore,
                    distanceMeters = finalDist,
                    coinsCollected = coinsCollected,
                    hearts = hearts.coerceAtLeast(0),
                    currentLocationId = nextLocationId,
                    activePowerUps = nextPowerUpsMap,
                    bossActive = bossActive,
                    bossHp = bossHp,
                    bossesDefeatedInRun = bossesDefeated,
                    banner = nextBanner,
                    singAlongLyric = nextLyric,
                    discoveredEggs = foundEggs,
                    powerUpsCollectedCount = powerUpsCount
                )

                if (gameOverNow) {
                    val initialSummary = RunSummary(
                        score = finalScore,
                        distanceMeters = finalDist,
                        coinsCollected = coinsCollected,
                        bossDefeated = bossesDefeated > 0,
                        locationId = nextLocationId,
                        discoveredEggs = foundEggs,
                        newlyUnlockedAchievements = emptyList(),
                        finalIdiom = finalIdiom
                    )
                    runSummary = initialSummary
                    scope.launch {
                        val unlockedAchs = try {
                            withTimeoutOrNull(8000L) {
                                onSaveRun(
                                    hero.id,
                                    costume.id,
                                    nextLocationId,
                                    finalScore,
                                    finalDist,
                                    coinsCollected,
                                    bossesDefeated > 0,
                                    foundEggs
                                )
                            } ?: emptyList()
                        } catch (_: Exception) {
                            emptyList()
                        }
                        if (unlockedAchs.isNotEmpty() && runSummary == initialSummary) {
                            runSummary = initialSummary.copy(newlyUnlockedAchievements = unlockedAchs)
                        }
                    }
                }
            }
        }
    }

    val currentLocation = GameCatalog.locationById(hud.currentLocationId)
    val jumpLift = if (jumpPhase > 0f) sin(jumpPhase * PI).toFloat() else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        RunnerCanvas(
            location = currentLocation,
            hero = hero,
            costume = costume,
            playerLaneFloat = playerLaneFloat,
            jumpOffset = jumpLift,
            isSliding = slideTimer > 0f,
            runCycle = runCycle,
            scrollOffset = scrollOffset,
            obstacles = obstacles,
            collectibles = collectibles,
            projectiles = projectiles,
            activePowerUps = hud.activePowerUps,
            bossActive = hud.bossActive,
            bossLaneFloat = bossLaneFloat,
            bossHp = hud.bossHp,
            bossMaxHp = hud.bossMaxHp,
            onSwipeLeft = ::moveLeft,
            onSwipeRight = ::moveRight,
            onSwipeUp = ::triggerJump,
            onSwipeDown = ::triggerSlide,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score & Distance Pill
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = "${hud.score} PTS • ${hud.distanceMeters}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = currentLocation.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE082)
                        )
                    }
                }

                // Hearts + Barya + Music + Pause
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Heart",
                                    tint = if (idx < hud.hearts) Color(0xFFEF4444) else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(4.dp))
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Barya",
                                tint = Color(0xFFFFB703),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${hud.coinsCollected}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                            contentDescription = "Music"
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { hud = hud.copy(isPaused = !hud.isPaused) },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("pause_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(id = R.string.pause_game)
                        )
                    }
                }
            }

            // Active Power-ups Row
            if (hud.activePowerUps.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hud.activePowerUps.forEach { (type, rem) ->
                        Surface(
                            color = type.badgeColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${type.label} ${rem.toInt() + 1}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Boss Chase HP Banner
            if (hud.bossActive) {
                Surface(
                    color = Color(0xFF3B0764).copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "KONTRABIDA BOSS CHASE! (${hud.bossHp}/${hud.bossMaxHp} HP)",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFD60A)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (hud.bossHp.toFloat() / hud.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = Color(0xFFEF4444),
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 90s OPM Sing-Along Lyric Ticker
            Surface(
                color = Color(0xFF0B2545).copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = hud.singAlongLyric,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF7CE8D8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            // Comedic Pinoy Idiom / Payo / Agik Toast Banner
            AnimatedVisibility(
                visible = hud.banner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                hud.banner?.let { banner ->
                    Surface(
                        color = if (banner.isAlert) Color(0xFFD62828) else Color(0xFFFFB703),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = banner.text,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (banner.isAlert) Color.White else Color(0xFF0B2545),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Accessible On-Screen Arcade Controls at Bottom (Works alongside Swipe gestures!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ArcadeControlButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kaliwa",
                    onClick = ::moveLeft,
                    tag = "ctrl_left"
                )
                ArcadeControlButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Kanan",
                    onClick = ::moveRight,
                    tag = "ctrl_right"
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ArcadeControlButton(
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Slide",
                    onClick = ::triggerSlide,
                    tag = "ctrl_slide"
                )
                ArcadeControlButton(
                    icon = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Talon",
                    onClick = ::triggerJump,
                    tag = "ctrl_jump"
                )
            }
        }

        // Pause Overlay
        if (hud.isPaused && runSummary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Pahinga Muna, Bayani!",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Higop muna ng tubig o taho bago tumakbo ulit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { hud = hud.copy(isPaused = false) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_game_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(id = R.string.resume_game))
                        }
                        OutlinedButton(
                            onClick = onExitGame,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("exit_game_button")
                        ) {
                            Text(stringResource(id = R.string.back_home))
                        }
                    }
                }
            }
        }

        // Game Over Summary Overlay
        runSummary?.let { summary ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.74f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tapos ang Takbo!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "\"${summary.finalIdiom}\"",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SummaryRow("Final Score", "${summary.score} pts")
                                SummaryRow("Distance", "${summary.distanceMeters} m")
                                SummaryRow("Barya Earned", "+${summary.coinsCollected}")
                                SummaryRow("Boss Chase", if (summary.bossDefeated) "Panalo!" else "Next time!")
                                if (summary.discoveredEggs.isNotEmpty()) {
                                    SummaryRow("Easter Eggs", "${summary.discoveredEggs.size} found")
                                }
                            }
                        }
                        if (summary.newlyUnlockedAchievements.isNotEmpty()) {
                            Surface(
                                color = Color(0xFF1B7F5C).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Bagong Achievement Unlocked: ${summary.newlyUnlockedAchievements.joinToString()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF1B7F5C),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Button(
                            onClick = ::resetRun,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("play_again_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(id = R.string.play_again))
                        }
                        OutlinedButton(
                            onClick = onExitGame,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("summary_home_button")
                        ) {
                            Text(stringResource(id = R.string.back_home))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadeControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = Color.Black.copy(alpha = 0.52f),
        shape = CircleShape,
        modifier = Modifier.size(54.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
