package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.CostumeDefinition
import com.example.data.HeroDefinition
import com.example.data.LocationTheme
import com.example.data.PowerUpType
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun RunnerCanvas(
    location: LocationTheme,
    hero: HeroDefinition,
    costume: CostumeDefinition,
    playerLaneFloat: Float,
    jumpOffset: Float, // 0f ground -> 1f peak
    isSliding: Boolean,
    runCycle: Float,
    scrollOffset: Float,
    obstacles: List<RunnerObstacle>,
    collectibles: List<RunnerCollectible>,
    projectiles: List<TsinelasProjectile>,
    activePowerUps: Map<PowerUpType, Float>,
    bossActive: Boolean,
    bossLaneFloat: Float,
    bossHp: Int,
    bossMaxHp: Int,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentOnSwipeDown by rememberUpdatedState(onSwipeDown)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var dragAccumX = 0f
                var dragAccumY = 0f
                var gestureFired = false
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        gestureFired = false
                    },
                    onDragEnd = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        gestureFired = false
                    },
                    onDragCancel = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        gestureFired = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (gestureFired) return@detectDragGestures
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                        val threshold = 28f
                        if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                            gestureFired = true
                            if (abs(dragAccumX) > abs(dragAccumY)) {
                                if (dragAccumX > 0f) currentOnSwipeRight() else currentOnSwipeLeft()
                            } else {
                                if (dragAccumY < 0f) currentOnSwipeUp() else currentOnSwipeDown()
                            }
                        }
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.28f
        val groundH = h - horizonY

        // 1. Sky backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(location.skyTop, location.skyBottom),
                startY = 0f,
                endY = horizonY + 40f
            ),
            size = Size(w, horizonY + 40f)
        )

        // Philippine sun / moon on horizon
        drawCircle(
            color = Color(0xFFFFD166).copy(alpha = 0.75f),
            radius = w * 0.14f,
            center = Offset(w * 0.5f, horizonY - w * 0.03f)
        )

        // Intramuros / City silhouette skyline
        drawSkylineSilhouettes(w, horizonY, location)

        // 2. Sidewalk / Earth outside perspective road
        drawRect(
            color = location.wallColor.copy(alpha = 0.85f),
            topLeft = Offset(0f, horizonY),
            size = Size(w, groundH)
        )

        // 3. Perspective 3-lane Road
        val roadTopHalf = w * 0.14f
        val roadBottomHalf = w * 0.46f
        val roadPath = Path().apply {
            moveTo(w * 0.5f - roadTopHalf, horizonY)
            lineTo(w * 0.5f + roadTopHalf, horizonY)
            lineTo(w * 0.5f + roadBottomHalf, h)
            lineTo(w * 0.5f - roadBottomHalf, h)
            close()
        }
        drawPath(roadPath, color = location.roadColor)

        // Roadside stone curbs
        drawLine(
            color = location.trimColor,
            start = Offset(w * 0.5f - roadTopHalf, horizonY),
            end = Offset(w * 0.5f - roadBottomHalf, h),
            strokeWidth = 8f
        )
        drawLine(
            color = location.trimColor,
            start = Offset(w * 0.5f + roadTopHalf, horizonY),
            end = Offset(w * 0.5f + roadBottomHalf, h),
            strokeWidth = 8f
        )

        // Scrolling perspective lane dividers & cobblestone bands
        val stripeCount = 10
        for (i in 0 until stripeCount) {
            val rawZ = ((i.toFloat() / stripeCount) + (scrollOffset % 1f)) % 1f
            val perspZ = rawZ * rawZ // perspective acceleration toward camera
            val y = horizonY + perspZ * groundH
            val halfW = roadTopHalf + (roadBottomHalf - roadTopHalf) * perspZ
            val leftDivX = w * 0.5f - halfW / 3f
            val rightDivX = w * 0.5f + halfW / 3f
            val dashH = 8f + perspZ * 26f
            val dashW = 3f + perspZ * 6f

            drawLine(
                color = location.laneLineColor.copy(alpha = 0.75f),
                start = Offset(leftDivX, y),
                end = Offset(leftDivX, (y + dashH).coerceAtMost(h)),
                strokeWidth = dashW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = location.laneLineColor.copy(alpha = 0.75f),
                start = Offset(rightDivX, y),
                end = Offset(rightDivX, (y + dashH).coerceAtMost(h)),
                strokeWidth = dashW,
                cap = StrokeCap.Round
            )

            // Roadside festive lamps / trees / walls
            val postRadius = 5f + perspZ * 18f
            drawCircle(
                color = location.trimColor.copy(alpha = 0.8f),
                radius = postRadius,
                center = Offset(w * 0.5f - halfW - 18f - perspZ * 34f, y)
            )
            drawCircle(
                color = location.trimColor.copy(alpha = 0.8f),
                radius = postRadius,
                center = Offset(w * 0.5f + halfW + 18f + perspZ * 34f, y)
            )
        }

        // Festive Banderitas overhead across top sky!
        drawBanderitas(w, horizonY * 0.34f, scrollOffset)

        // Helper to map (lane, zProgress) -> screen (Offset, scale)
        fun project(laneFloat: Float, z: Float): Pair<Offset, Float> {
            val clampedZ = z.coerceIn(0.02f, 1.25f)
            val persp = clampedZ * clampedZ
            val y = horizonY + persp * (groundH * 0.90f)
            val halfW = roadTopHalf + (roadBottomHalf - roadTopHalf) * persp
            val laneOffset = (laneFloat - 1f) * (halfW * 0.64f)
            val x = w * 0.5f + laneOffset
            val scale = 0.24f + persp * 0.96f
            return Offset(x, y) to scale
        }

        // 4. Boss (hovering near horizon during Boss Chase!)
        if (bossActive) {
            val (bossPos, bossScale) = project(bossLaneFloat, 0.38f)
            drawKontrabidaBoss(bossPos, bossScale * 1.4f, runCycle, bossHp, bossMaxHp)
        }

        // 5. Collectibles & Obstacles sorted far-to-near for proper depth overlap
        val sortedCollectibles = collectibles
            .filter { !it.collected && it.zProgress in 0.05f..1.12f }
            .sortedBy { it.zProgress }
        for (item in sortedCollectibles) {
            val (pos, scale) = project(item.lane.toFloat(), item.zProgress)
            drawCollectible(pos, scale, item.kind, runCycle)
        }

        val sortedObstacles = obstacles
            .filter { it.zProgress in 0.05f..1.15f }
            .sortedBy { it.zProgress }
        for (obs in sortedObstacles) {
            val (pos, scale) = project(obs.lane.toFloat(), obs.zProgress)
            drawObstacle(pos, scale, obs.type, runCycle)
        }

        // 6. Flying Tsinelas Projectiles
        for (proj in projectiles) {
            val (pos, scale) = project(proj.lane.toFloat(), proj.zProgress)
            drawFlyingTsinelas(pos, scale, runCycle)
        }

        // 7. Player Hero + Costume at z = 0.94f
        val (playerBasePos, playerScale) = project(playerLaneFloat, 0.94f)
        drawHeroRunner(
            basePos = playerBasePos,
            scale = playerScale,
            hero = hero,
            costume = costume,
            jumpOffset = jumpOffset,
            isSliding = isSliding,
            runCycle = runCycle,
            hasTaho = activePowerUps.containsKey(PowerUpType.TAHO),
            hasShield = activePowerUps.containsKey(PowerUpType.CONTIS),
            hasMagnet = activePowerUps.containsKey(PowerUpType.SORBETES)
        )
    }
}

private fun DrawScope.drawSkylineSilhouettes(w: Float, horizonY: Float, location: LocationTheme) {
    val archColor = location.wallColor.copy(alpha = 0.65f)
    // Left Intramuros fort wall
    drawRect(
        color = archColor,
        topLeft = Offset(0f, horizonY - 52f),
        size = Size(w * 0.28f, 54f)
    )
    // Right bell tower / city structure
    drawRect(
        color = archColor,
        topLeft = Offset(w * 0.72f, horizonY - 68f),
        size = Size(w * 0.28f, 70f)
    )
    // Battlements
    for (i in 0..4) {
        drawRect(
            color = archColor,
            topLeft = Offset(i * (w * 0.055f), horizonY - 64f),
            size = Size(w * 0.035f, 14f)
        )
    }
}

private fun DrawScope.drawBanderitas(w: Float, y: Float, scrollOffset: Float) {
    val colors = listOf(
        Color(0xFFD62828),
        Color(0xFFFFB703),
        Color(0xFF00A896),
        Color(0xFF1D4ED8),
        Color(0xFFFB8500)
    )
    drawLine(
        color = Color(0xFF2B2D42).copy(alpha = 0.55f),
        start = Offset(0f, y - 8f),
        end = Offset(w, y + 6f),
        strokeWidth = 3f
    )
    val count = 11
    val step = w / count
    val sway = sin((scrollOffset * 6f).toDouble()).toFloat() * 4f
    for (i in 0 until count) {
        val x = i * step + step * 0.2f
        val flagPath = Path().apply {
            moveTo(x, y - 4f)
            lineTo(x + step * 0.6f, y + 2f)
            lineTo(x + step * 0.3f + sway, y + 28f)
            close()
        }
        drawPath(flagPath, color = colors[i % colors.size])
    }
}

private fun DrawScope.drawCollectible(
    pos: Offset,
    scale: Float,
    kind: CollectibleKind,
    runCycle: Float
) {
    val bob = sin((runCycle * 5f + pos.x * 0.02f).toDouble()).toFloat() * 6f * scale
    val center = Offset(pos.x, pos.y - 34f * scale + bob)

    when (kind) {
        CollectibleKind.BARYA -> {
            val r = 17f * scale
            drawCircle(color = Color(0xFFFFB703), radius = r, center = center)
            drawCircle(
                color = Color(0xFFFFE066),
                radius = r * 0.65f,
                center = center,
                style = Stroke(width = 3f * scale)
            )
            drawCircle(color = Color(0xFF9E6B00), radius = r * 0.2f, center = center)
        }
        CollectibleKind.TSINELAS -> {
            val r = 24f * scale
            drawCircle(color = Color(0xFFD62828).copy(alpha = 0.28f), radius = r * 1.25f, center = center)
            drawRoundRect(
                color = Color(0xFFD62828),
                topLeft = Offset(center.x - 10f * scale, center.y - 18f * scale),
                size = Size(20f * scale, 36f * scale),
                cornerRadius = CornerRadius(10f * scale, 10f * scale)
            )
            drawLine(
                color = Color(0xFFFFF8EE),
                start = Offset(center.x - 7f * scale, center.y),
                end = Offset(center.x, center.y - 9f * scale),
                strokeWidth = 3.5f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFF8EE),
                start = Offset(center.x + 7f * scale, center.y),
                end = Offset(center.x, center.y - 9f * scale),
                strokeWidth = 3.5f * scale,
                cap = StrokeCap.Round
            )
        }
        CollectibleKind.SORBETES -> {
            drawCircle(color = Color(0xFF00A896).copy(alpha = 0.25f), radius = 28f * scale, center = center)
            val cone = Path().apply {
                moveTo(center.x - 12f * scale, center.y)
                lineTo(center.x + 12f * scale, center.y)
                lineTo(center.x, center.y + 22f * scale)
                close()
            }
            drawPath(cone, color = Color(0xFFD99B52))
            drawCircle(color = Color(0xFFFFD166), radius = 10f * scale, center = Offset(center.x - 5f * scale, center.y - 4f * scale))
            drawCircle(color = Color(0xFF9B5DE5), radius = 10f * scale, center = Offset(center.x + 5f * scale, center.y - 6f * scale))
        }
        CollectibleKind.TAHO -> {
            drawCircle(color = Color(0xFFFB8500).copy(alpha = 0.3f), radius = 28f * scale, center = center)
            drawRoundRect(
                color = Color(0xFFFFF8EE),
                topLeft = Offset(center.x - 12f * scale, center.y - 14f * scale),
                size = Size(24f * scale, 28f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRect(
                color = Color(0xFF6B3E26),
                topLeft = Offset(center.x - 11f * scale, center.y - 12f * scale),
                size = Size(22f * scale, 8f * scale)
            )
        }
        CollectibleKind.CONTIS -> {
            drawCircle(color = Color(0xFFFFB703).copy(alpha = 0.35f), radius = 30f * scale, center = center)
            drawRoundRect(
                color = Color(0xFFFFE599),
                topLeft = Offset(center.x - 15f * scale, center.y - 10f * scale),
                size = Size(30f * scale, 20f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRect(
                color = Color(0xFF7F4F24),
                topLeft = Offset(center.x - 15f * scale, center.y - 3f * scale),
                size = Size(30f * scale, 5f * scale)
            )
        }
        CollectibleKind.GOLDEN_JEEP_EGG -> {
            drawCircle(color = Color(0xFFFFD60A).copy(alpha = 0.45f), radius = 32f * scale, center = center)
            drawRoundRect(
                color = Color(0xFFFFB703),
                topLeft = Offset(center.x - 18f * scale, center.y - 12f * scale),
                size = Size(36f * scale, 22f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            drawRect(
                color = Color(0xFF00A896),
                topLeft = Offset(center.x - 12f * scale, center.y - 8f * scale),
                size = Size(24f * scale, 8f * scale)
            )
        }
    }
}

private fun DrawScope.drawObstacle(
    pos: Offset,
    scale: Float,
    type: ObstacleType,
    runCycle: Float
) {
    when (type) {
        ObstacleType.TANOD -> {
            // Tanod patrol with vest, hat, & batuta
            val wobble = sin((runCycle * 8f).toDouble()).toFloat() * 4f * scale
            // Shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(pos.x - 24f * scale, pos.y - 6f * scale),
                size = Size(48f * scale, 12f * scale)
            )
            // Legs
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(pos.x - 8f * scale, pos.y - 24f * scale),
                end = Offset(pos.x - 10f * scale, pos.y - 2f * scale + wobble),
                strokeWidth = 8f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(pos.x + 8f * scale, pos.y - 24f * scale),
                end = Offset(pos.x + 10f * scale, pos.y - 2f * scale - wobble),
                strokeWidth = 8f * scale,
                cap = StrokeCap.Round
            )
            // Tanod Vest Torso
            drawRoundRect(
                color = Color(0xFF1D4ED8),
                topLeft = Offset(pos.x - 19f * scale, pos.y - 64f * scale),
                size = Size(38f * scale, 42f * scale),
                cornerRadius = CornerRadius(10f * scale, 10f * scale)
            )
            // Reflective Neon Vest Stripe
            drawRect(
                color = Color(0xFFCCFF00),
                topLeft = Offset(pos.x - 17f * scale, pos.y - 48f * scale),
                size = Size(34f * scale, 8f * scale)
            )
            // Head + Tanod Cap
            drawCircle(
                color = Color(0xFFD99B66),
                radius = 15f * scale,
                center = Offset(pos.x, pos.y - 78f * scale)
            )
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(pos.x - 16f * scale, pos.y - 94f * scale),
                size = Size(32f * scale, 10f * scale),
                cornerRadius = CornerRadius(4f * scale, 4f * scale)
            )
            // Batuta
            drawLine(
                color = Color(0xFF7F4F24),
                start = Offset(pos.x + 18f * scale, pos.y - 44f * scale),
                end = Offset(pos.x + 30f * scale, pos.y - 68f * scale),
                strokeWidth = 6f * scale,
                cap = StrokeCap.Round
            )
        }
        ObstacleType.KARITON -> {
            drawOval(
                color = Color.Black.copy(alpha = 0.25f),
                topLeft = Offset(pos.x - 32f * scale, pos.y - 6f * scale),
                size = Size(64f * scale, 12f * scale)
            )
            drawRoundRect(
                color = Color(0xFF9C6644),
                topLeft = Offset(pos.x - 30f * scale, pos.y - 44f * scale),
                size = Size(60f * scale, 32f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRect(
                color = Color(0xFF7F5539),
                topLeft = Offset(pos.x - 28f * scale, pos.y - 34f * scale),
                size = Size(56f * scale, 6f * scale)
            )
            drawCircle(color = Color(0xFF222222), radius = 10f * scale, center = Offset(pos.x - 18f * scale, pos.y - 8f * scale))
            drawCircle(color = Color(0xFF222222), radius = 10f * scale, center = Offset(pos.x + 18f * scale, pos.y - 8f * scale))
        }
        ObstacleType.BARRICADE -> {
            drawRoundRect(
                color = Color(0xFFFB8500),
                topLeft = Offset(pos.x - 34f * scale, pos.y - 40f * scale),
                size = Size(68f * scale, 24f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(pos.x - 20f * scale, pos.y - 40f * scale),
                size = Size(12f * scale, 24f * scale)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(pos.x + 8f * scale, pos.y - 40f * scale),
                size = Size(12f * scale, 24f * scale)
            )
            drawRect(color = Color(0xFF334155), topLeft = Offset(pos.x - 26f * scale, pos.y - 16f * scale), size = Size(8f * scale, 16f * scale))
            drawRect(color = Color(0xFF334155), topLeft = Offset(pos.x + 18f * scale, pos.y - 16f * scale), size = Size(8f * scale, 16f * scale))
        }
        ObstacleType.JEEPNEY_ARCH -> {
            // High banner overhead -> player must SLIDE under!
            drawRect(color = Color(0xFF475569), topLeft = Offset(pos.x - 36f * scale, pos.y - 102f * scale), size = Size(7f * scale, 102f * scale))
            drawRect(color = Color(0xFF475569), topLeft = Offset(pos.x + 29f * scale, pos.y - 102f * scale), size = Size(7f * scale, 102f * scale))
            drawRoundRect(
                color = Color(0xFFD62828),
                topLeft = Offset(pos.x - 38f * scale, pos.y - 106f * scale),
                size = Size(76f * scale, 46f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            drawRect(
                color = Color(0xFFFFB703),
                topLeft = Offset(pos.x - 30f * scale, pos.y - 96f * scale),
                size = Size(60f * scale, 14f * scale)
            )
        }
        ObstacleType.POTHOLE -> {
            drawOval(
                color = Color(0xFF1F1D2B),
                topLeft = Offset(pos.x - 30f * scale, pos.y - 16f * scale),
                size = Size(60f * scale, 22f * scale)
            )
            drawOval(
                color = Color(0xFFFFB703),
                topLeft = Offset(pos.x - 32f * scale, pos.y - 18f * scale),
                size = Size(64f * scale, 24f * scale),
                style = Stroke(width = 3f * scale)
            )
        }
        ObstacleType.BOSS_CRATE -> {
            drawRoundRect(
                color = Color(0xFF6B21A8),
                topLeft = Offset(pos.x - 24f * scale, pos.y - 46f * scale),
                size = Size(48f * scale, 44f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            drawLine(
                color = Color(0xFFFFD60A),
                start = Offset(pos.x - 18f * scale, pos.y - 40f * scale),
                end = Offset(pos.x + 18f * scale, pos.y - 8f * scale),
                strokeWidth = 4f * scale
            )
            drawLine(
                color = Color(0xFFFFD60A),
                start = Offset(pos.x + 18f * scale, pos.y - 40f * scale),
                end = Offset(pos.x - 18f * scale, pos.y - 8f * scale),
                strokeWidth = 4f * scale
            )
        }
    }
}

private fun DrawScope.drawFlyingTsinelas(pos: Offset, scale: Float, runCycle: Float) {
    val spin = sin((runCycle * 18f).toDouble()).toFloat() * 10f * scale
    drawRoundRect(
        color = Color(0xFFD62828),
        topLeft = Offset(pos.x - 10f * scale + spin * 0.2f, pos.y - 40f * scale),
        size = Size(20f * scale, 32f * scale),
        cornerRadius = CornerRadius(9f * scale, 9f * scale)
    )
    drawCircle(
        color = Color(0xFFFFB703).copy(alpha = 0.55f),
        radius = 18f * scale,
        center = Offset(pos.x, pos.y - 24f * scale),
        style = Stroke(width = 3f * scale)
    )
}

private fun DrawScope.drawKontrabidaBoss(
    pos: Offset,
    scale: Float,
    runCycle: Float,
    hp: Int,
    maxHp: Int
) {
    val hover = sin((runCycle * 4f).toDouble()).toFloat() * 10f * scale
    val center = Offset(pos.x, pos.y - 80f * scale + hover)

    // Hovering Boss Vehicle / Siren Pod
    drawRoundRect(
        color = Color(0xFF1E1B4B),
        topLeft = Offset(center.x - 42f * scale, center.y - 10f * scale),
        size = Size(84f * scale, 36f * scale),
        cornerRadius = CornerRadius(14f * scale, 14f * scale)
    )
    // Flashing red/blue siren lights
    val sirenFlash = ((runCycle * 6f).toInt() % 2 == 0)
    drawCircle(
        color = if (sirenFlash) Color(0xFFEF4444) else Color(0xFF3B82F6),
        radius = 10f * scale,
        center = Offset(center.x - 24f * scale, center.y - 16f * scale)
    )
    drawCircle(
        color = if (!sirenFlash) Color(0xFFEF4444) else Color(0xFF3B82F6),
        radius = 10f * scale,
        center = Offset(center.x + 24f * scale, center.y - 16f * scale)
    )
    // Kontrabida Head & Shades
    drawCircle(
        color = Color(0xFFD99B66),
        radius = 20f * scale,
        center = Offset(center.x, center.y - 28f * scale)
    )
    drawRect(
        color = Color.Black,
        topLeft = Offset(center.x - 15f * scale, center.y - 34f * scale),
        size = Size(30f * scale, 8f * scale)
    )
    // Mini Boss HP bar above sprite
    val barW = 72f * scale
    val pct = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRect(
        color = Color.Black.copy(alpha = 0.65f),
        topLeft = Offset(center.x - barW / 2f, center.y - 58f * scale),
        size = Size(barW, 8f * scale)
    )
    drawRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(center.x - barW / 2f, center.y - 58f * scale),
        size = Size(barW * pct, 8f * scale)
    )
}

private fun DrawScope.drawHeroRunner(
    basePos: Offset,
    scale: Float,
    hero: HeroDefinition,
    costume: CostumeDefinition,
    jumpOffset: Float,
    isSliding: Boolean,
    runCycle: Float,
    hasTaho: Boolean,
    hasShield: Boolean,
    hasMagnet: Boolean
) {
    // Shadow stays on the ground, shrinks when jumping
    val shadowScale = (1f - jumpOffset * 0.45f).coerceIn(0.45f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(basePos.x - 24f * scale * shadowScale, basePos.y - 6f * scale),
        size = Size(48f * scale * shadowScale, 12f * scale * shadowScale)
    )

    val jumpLift = jumpOffset * 115f * scale
    val crouchSquash = if (isSliding) 0.55f else 1f
    val pos = Offset(basePos.x, basePos.y - jumpLift)

    val bodyColor = if (costume.id == "default") hero.primaryColor else costume.primaryFabric
    val accentColor = if (costume.id == "default") hero.accentColor else costume.accentFabric

    // Active Power-Up Auras
    if (hasTaho) {
        drawCircle(
            color = Color(0xFFFB8500).copy(alpha = 0.32f),
            radius = 58f * scale,
            center = Offset(pos.x, pos.y - 44f * scale * crouchSquash)
        )
    }
    if (hasShield) {
        drawCircle(
            color = Color(0xFFFFB703).copy(alpha = 0.7f),
            radius = 54f * scale,
            center = Offset(pos.x, pos.y - 46f * scale * crouchSquash),
            style = Stroke(width = 4f * scale)
        )
    }
    if (hasMagnet) {
        drawCircle(
            color = Color(0xFF00A896).copy(alpha = 0.35f),
            radius = 64f * scale,
            center = Offset(pos.x, pos.y - 44f * scale * crouchSquash),
            style = Stroke(width = 3f * scale)
        )
    }

    val stride = sin((runCycle * 10f).toDouble()).toFloat() * 14f * scale

    // Legs
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(pos.x - 8f * scale, pos.y - 26f * scale * crouchSquash),
        end = Offset(pos.x - 10f * scale, pos.y - 2f * scale + (if (isSliding) 0f else stride)),
        strokeWidth = 9f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(pos.x + 8f * scale, pos.y - 26f * scale * crouchSquash),
        end = Offset(pos.x + 10f * scale, pos.y - 2f * scale - (if (isSliding) 0f else stride)),
        strokeWidth = 9f * scale,
        cap = StrokeCap.Round
    )

    // Torso
    val torsoTop = pos.y - 68f * scale * crouchSquash
    val torsoH = 44f * scale * crouchSquash
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(pos.x - 19f * scale, torsoTop),
        size = Size(38f * scale, torsoH),
        cornerRadius = CornerRadius(12f * scale, 12f * scale)
    )
    // Costume Alampay / Tie / Sash accent
    drawRoundRect(
        color = accentColor,
        topLeft = Offset(pos.x - 15f * scale, torsoTop + 4f * scale),
        size = Size(30f * scale, 10f * scale),
        cornerRadius = CornerRadius(5f * scale, 5f * scale)
    )

    // Head
    val headCenter = Offset(pos.x, torsoTop - 16f * scale)
    drawCircle(
        color = Color(0xFFD99B66),
        radius = 16f * scale,
        center = headCenter
    )
    // Hair
    drawArc(
        color = Color(0xFF1A1C24),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 16f * scale, headCenter.y - 17f * scale),
        size = Size(32f * scale, 18f * scale)
    )

    // Costume Hats / Shades
    when (costume.hatStyle) {
        "SALAKOT" -> {
            val salakot = Path().apply {
                moveTo(headCenter.x - 28f * scale, headCenter.y - 10f * scale)
                lineTo(headCenter.x, headCenter.y - 32f * scale)
                lineTo(headCenter.x + 28f * scale, headCenter.y - 10f * scale)
                close()
            }
            drawPath(salakot, color = Color(0xFFE09F3E))
        }
        "BOWLER" -> {
            drawRoundRect(
                color = Color(0xFF0B2545),
                topLeft = Offset(headCenter.x - 18f * scale, headCenter.y - 26f * scale),
                size = Size(36f * scale, 14f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRect(
                color = Color(0xFFFFB703),
                topLeft = Offset(headCenter.x - 22f * scale, headCenter.y - 14f * scale),
                size = Size(44f * scale, 4f * scale)
            )
        }
        "SHADES" -> {
            drawRect(
                color = Color(0xFF111827),
                topLeft = Offset(headCenter.x - 13f * scale, headCenter.y - 4f * scale),
                size = Size(26f * scale, 6f * scale)
            )
        }
        "CAP" -> {
            drawRoundRect(
                color = Color(0xFFD62828),
                topLeft = Offset(headCenter.x - 16f * scale, headCenter.y - 22f * scale),
                size = Size(34f * scale, 10f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
        }
    }
}
