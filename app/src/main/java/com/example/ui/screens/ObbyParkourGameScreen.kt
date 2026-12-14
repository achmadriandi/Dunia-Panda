package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.drawStar
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.math.sin

private enum class ObbyTileType { SOLID, LAVA, BOUNCE, MOVING, CHECKPOINT, FINISH }

private data class ObbyPlatform(
    val baseX: Float,
    val y: Float,
    val width: Float,
    val height: Float = 26f,
    val color: Color,
    val type: ObbyTileType = ObbyTileType.SOLID,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 1.5f
)

private data class ObbyCoin(val x: Float, val y: Float)

@Composable
fun ObbyParkourGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    val platforms = remember {
        listOf(
            // Stage 1: Tangga Pelangi
            ObbyPlatform(40f, 520f, 220f, 36f, Color(0xFF22C55E), ObbyTileType.SOLID),
            ObbyPlatform(310f, 470f, 130f, 26f, Color(0xFF3B82F6), ObbyTileType.SOLID),
            ObbyPlatform(490f, 420f, 130f, 26f, Color(0xFFA855F7), ObbyTileType.SOLID),
            ObbyPlatform(670f, 380f, 160f, 28f, Color(0xFF10B981), ObbyTileType.CHECKPOINT),

            // Stage 2: Lompatan Lava & Trampolin
            ObbyPlatform(880f, 430f, 140f, 26f, Color(0xFFF59E0B), ObbyTileType.SOLID),
            ObbyPlatform(1030f, 445f, 95f, 20f, LavaRed, ObbyTileType.LAVA),
            ObbyPlatform(1140f, 430f, 130f, 26f, Color(0xFF06B6D4), ObbyTileType.BOUNCE),
            ObbyPlatform(1330f, 300f, 160f, 28f, Color(0xFFEC4899), ObbyTileType.CHECKPOINT),

            // Stage 3: Jembatan Bergerak
            ObbyPlatform(1540f, 330f, 130f, 24f, Color(0xFF8B5CF6), ObbyTileType.MOVING, moveRange = 75f, moveSpeed = 1.8f),
            ObbyPlatform(1780f, 290f, 130f, 24f, Color(0xFF0EA5E9), ObbyTileType.MOVING, moveRange = 80f, moveSpeed = 2.1f),
            ObbyPlatform(2010f, 320f, 160f, 28f, Color(0xFF10B981), ObbyTileType.CHECKPOINT),

            // Stage 4: Puncak Menara Bintang
            ObbyPlatform(2210f, 340f, 110f, 24f, Color(0xFFF97316), ObbyTileType.BOUNCE),
            ObbyPlatform(2380f, 220f, 120f, 24f, Color(0xFFEAB308), ObbyTileType.SOLID),
            ObbyPlatform(2530f, 245f, 90f, 20f, LavaRed, ObbyTileType.LAVA),
            ObbyPlatform(2640f, 200f, 210f, 34f, StarYellow, ObbyTileType.FINISH)
        )
    }

    val initialCoins = remember {
        listOf(
            ObbyCoin(375f, 415f),
            ObbyCoin(555f, 365f),
            ObbyCoin(950f, 375f),
            ObbyCoin(1205f, 270f),
            ObbyCoin(1605f, 270f),
            ObbyCoin(1845f, 230f),
            ObbyCoin(2265f, 190f),
            ObbyCoin(2440f, 160f)
        )
    }

    var gameSessionId by remember { mutableIntStateOf(0) }
    var playerX by remember { mutableFloatStateOf(110f) }
    var playerY by remember { mutableFloatStateOf(440f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var isGrounded by remember { mutableStateOf(false) }
    var checkpointX by remember { mutableFloatStateOf(110f) }
    var checkpointY by remember { mutableFloatStateOf(440f) }
    var checkpointStage by remember { mutableIntStateOf(1) }
    var elapsedTime by remember { mutableFloatStateOf(0f) }
    var facingRight by remember { mutableStateOf(true) }

    var moveLeft by remember { mutableStateOf(false) }
    var moveRight by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }

    val collectedCoins = remember { mutableStateListOf<Int>() }
    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetGame() {
        playerX = 110f
        playerY = 440f
        velY = 0f
        isGrounded = false
        checkpointX = 110f
        checkpointY = 440f
        checkpointStage = 1
        elapsedTime = 0f
        collectedCoins.clear()
        isCompleted = false
        rewardSent = false
        gameSessionId++
    }

    LaunchedEffect(gameSessionId, isCompleted) {
        if (isCompleted) return@LaunchedEffect
        var lastNanos = 0L
        while (!isCompleted) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                elapsedTime += dt

                val moveDir = (if (moveRight) 1f else 0f) - (if (moveLeft) 1f else 0f)
                if (moveDir != 0f) {
                    facingRight = moveDir > 0f
                    playerX = (playerX + moveDir * 290f * dt).coerceIn(20f, 2820f)
                }

                if (jumpQueued && isGrounded) {
                    velY = -620f
                    isGrounded = false
                    jumpQueued = false
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                val prevBottom = playerY + 46f
                velY = (velY + 1380f * dt).coerceAtMost(900f)
                playerY += velY * dt
                val newBottom = playerY + 46f

                isGrounded = false
                val playerLeft = playerX - 20f
                val playerRight = playerX + 20f

                for ((index, p) in platforms.withIndex()) {
                    val curX = p.baseX + if (p.type == ObbyTileType.MOVING) sin(elapsedTime * p.moveSpeed) * p.moveRange else 0f
                    val overlapsX = playerRight > curX && playerLeft < curX + p.width

                    if (p.type == ObbyTileType.LAVA) {
                        val overlapsY = newBottom >= p.y && playerY <= p.y + p.height
                        if (overlapsX && overlapsY) {
                            playerX = checkpointX
                            playerY = checkpointY
                            velY = 0f
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            break
                        }
                    } else if (overlapsX && velY >= 0f && prevBottom <= p.y + 18f && newBottom >= p.y) {
                        playerY = p.y - 46f
                        when (p.type) {
                            ObbyTileType.BOUNCE -> {
                                velY = -860f
                                isGrounded = false
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            ObbyTileType.CHECKPOINT -> {
                                velY = 0f
                                isGrounded = true
                                checkpointX = curX + p.width / 2f
                                checkpointY = p.y - 54f
                                val stageNum = when {
                                    index >= 10 -> 4
                                    index >= 7 -> 3
                                    else -> 2
                                }
                                if (stageNum > checkpointStage) checkpointStage = stageNum
                            }
                            ObbyTileType.FINISH -> {
                                velY = 0f
                                isGrounded = true
                                isCompleted = true
                                if (!rewardSent) {
                                    rewardSent = true
                                    val bonus = if (collectedCoins.size >= 5) 6L else 5L
                                    onGameCompleted(
                                        GameZone.OBBY,
                                        "Finis Obby Pelangi (${collectedCoins.size} koin)",
                                        bonus,
                                        PandaSticker.OBBY_CHAMP
                                    )
                                }
                            }
                            else -> {
                                velY = 0f
                                isGrounded = true
                                if (p.type == ObbyTileType.MOVING) {
                                    // Gentle horizontal carry feel
                                }
                            }
                        }
                    }
                }

                // Collect coins
                initialCoins.forEachIndexed { idx, coin ->
                    if (!collectedCoins.contains(idx)) {
                        val dx = abs(playerX - coin.x)
                        val dy = abs((playerY + 23f) - coin.y)
                        if (dx < 34f && dy < 34f) {
                            collectedCoins.add(idx)
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }

                // Fell into clouds -> respawn at checkpoint
                if (playerY > 680f) {
                    playerX = checkpointX
                    playerY = checkpointY
                    velY = 0f
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFFF0F9FF))
                )
            )
    ) {
        // World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = size.height / 640f
            val camX = (playerX - (size.width / scale) * 0.36f).coerceIn(0f, 2900f - size.width / scale)

            fun wx(x: Float) = (x - camX) * scale
            fun wy(y: Float) = y * scale

            // Fluffy sky clouds
            for (i in 0..8) {
                val cloudX = wx(i * 360f + 90f - (elapsedTime * 10f % 360f))
                val cloudY = wy(85f + (i % 3) * 55f)
                drawOval(Color.White.copy(alpha = 0.7f), Offset(cloudX, cloudY), Size(140f * scale, 52f * scale))
                drawOval(Color.White.copy(alpha = 0.7f), Offset(cloudX + 35f * scale, cloudY - 18f * scale), Size(90f * scale, 52f * scale))
            }

            // Platforms
            platforms.forEach { p ->
                val curX = p.baseX + if (p.type == ObbyTileType.MOVING) sin(elapsedTime * p.moveSpeed) * p.moveRange else 0f
                val px = wx(curX)
                val py = wy(p.y)
                val pw = p.width * scale
                val ph = p.height * scale

                // 3D depth shadow under block
                drawRoundRect(
                    color = Color(0x330F172A),
                    topLeft = Offset(px + 4f * scale, py + 6f * scale),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(10f * scale, 10f * scale)
                )
                drawRoundRect(
                    color = p.color,
                    topLeft = Offset(px, py),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(10f * scale, 10f * scale)
                )
                // Stud highlights on top
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(px + 8f * scale, py + 3f * scale),
                    size = Size(pw - 16f * scale, 5f * scale),
                    cornerRadius = CornerRadius(4f * scale, 4f * scale)
                )

                if (p.type == ObbyTileType.CHECKPOINT) {
                    val poleX = px + pw * 0.5f
                    drawLine(Color(0xFF1E293B), Offset(poleX, py), Offset(poleX, py - 58f * scale), strokeWidth = 5f * scale)
                    drawRoundRect(
                        color = BambooGreen,
                        topLeft = Offset(poleX, py - 58f * scale),
                        size = Size(34f * scale, 22f * scale),
                        cornerRadius = CornerRadius(4f * scale, 4f * scale)
                    )
                } else if (p.type == ObbyTileType.FINISH) {
                    val portalX = px + pw * 0.5f
                    drawCircle(Color(0x55FFD166), radius = 48f * scale, center = Offset(portalX, py - 52f * scale))
                    drawStar(Offset(portalX, py - 52f * scale), 30f * scale, Color(0xFFFF9F1C))
                } else if (p.type == ObbyTileType.BOUNCE) {
                    drawRoundRect(
                        color = Color(0xFFA7F3D0),
                        topLeft = Offset(px + 12f * scale, py - 8f * scale),
                        size = Size(pw - 24f * scale, 10f * scale),
                        cornerRadius = CornerRadius(6f * scale, 6f * scale)
                    )
                }
            }

            // Collectible Stars
            initialCoins.forEachIndexed { idx, coin ->
                if (!collectedCoins.contains(idx)) {
                    val bob = sin(elapsedTime * 4f + idx) * 6f
                    drawStar(Offset(wx(coin.x), wy(coin.y + bob)), 18f * scale, StarYellow)
                }
            }

            // Blocky Poko Player Sprite
            val sx = wx(playerX)
            val sy = wy(playerY)
            // Body
            drawRoundRect(
                color = BloxBlue,
                topLeft = Offset(sx - 16f * scale, sy + 22f * scale),
                size = Size(32f * scale, 22f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            // Head
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(sx - 18f * scale, sy),
                size = Size(36f * scale, 28f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(sx - 18f * scale, sy),
                size = Size(36f * scale, 28f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale),
                style = Stroke(width = 2.5f * scale)
            )
            // Ears
            drawCircle(Color(0xFF1E293B), 7f * scale, Offset(sx - 13f * scale, sy - 2f * scale))
            drawCircle(Color(0xFF1E293B), 7f * scale, Offset(sx + 13f * scale, sy - 2f * scale))
            // Eyes shifted slightly toward facing direction
            val eyeShift = if (facingRight) 4f * scale else -4f * scale
            drawCircle(Color(0xFF1E293B), 4.5f * scale, Offset(sx - 6f * scale + eyeShift, sy + 13f * scale))
            drawCircle(Color(0xFF1E293B), 4.5f * scale, Offset(sx + 7f * scale + eyeShift, sy + 13f * scale))
        }

        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("obby_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = BambooGreen, modifier = Modifier.size(18.dp))
                        Text("Tahap $checkpointStage/4", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(18.dp))
                        Text("${collectedCoins.size}/${initialCoins.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                IconButton(onClick = { resetGame() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Replay, contentDescription = "Ulangi Obby")
                }
            }
        }

        // Bottom On-Screen Arcade Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                HoldControlButton(
                    isPressed = moveLeft,
                    onPressedChange = { moveLeft = it },
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    description = "Gerak Kiri",
                    modifier = Modifier.testTag("obby_left_btn")
                )
                HoldControlButton(
                    isPressed = moveRight,
                    onPressedChange = { moveRight = it },
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    description = "Gerak Kanan",
                    modifier = Modifier.testTag("obby_right_btn")
                )
            }

            Surface(
                shape = CircleShape,
                color = BambooGreen,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            jumpQueued = true
                        })
                    }
                    .testTag("obby_jump_btn")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(30.dp))
                    Text("LOMPAT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Juara Obby Pelangi!",
            subtitle = "Kamu berhasil menaklukkan seluruh menara pelangi dan mengumpulkan ${collectedCoins.size} bintang!",
            starsEarned = if (collectedCoins.size >= 5) 6 else 5,
            unlockedSticker = PandaSticker.OBBY_CHAMP,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetGame() },
            onBackHome = onBack
        )
    }
}

@Composable
private fun HoldControlButton(
    isPressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (isPressed) BloxBlue else Color.White.copy(alpha = 0.90f),
        shadowElevation = 6.dp,
        modifier = modifier
            .size(68.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressedChange(true)
                        tryAwaitRelease()
                        onPressedChange(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (isPressed) Color.White else Color(0xFF1E293B),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}
