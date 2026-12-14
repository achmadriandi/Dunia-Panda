package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Warning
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
import kotlin.random.Random

private data class FallingMeteor(
    val x: Float,
    var y: Float,
    val radius: Float = 24f,
    val speed: Float = 260f
)

@Composable
fun DisasterSurvivalGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    // Normalized world space: 600 wide x 720 tall
    val platforms = remember {
        listOf(
            Triple(0f, 560f, 600f),      // Ground island
            Triple(70f, 445f, 160f),     // Left tier 1
            Triple(370f, 445f, 160f),    // Right tier 1
            Triple(185f, 330f, 230f),    // Tower tier 2
            Triple(230f, 215f, 140f)     // High roof safe spot
        )
    }

    var sessionId by remember { mutableIntStateOf(0) }
    var wave by remember { mutableIntStateOf(1) } // 1: Meteor, 2: Banjir Naik, 3: Angin Topan & Bintang
    var waveTimer by remember { mutableFloatStateOf(10f) }
    var lives by remember { mutableIntStateOf(3) }
    var invulnTimer by remember { mutableFloatStateOf(0f) }

    var playerX by remember { mutableFloatStateOf(300f) }
    var playerY by remember { mutableFloatStateOf(505f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var isGrounded by remember { mutableStateOf(true) }

    var moveLeft by remember { mutableStateOf(false) }
    var moveRight by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }

    val meteors = remember { mutableStateListOf<FallingMeteor>() }
    var floodY by remember { mutableFloatStateOf(660f) }
    var spawnAccum by remember { mutableFloatStateOf(0f) }
    var bonusStars by remember { mutableIntStateOf(0) }
    var bonusStarPos by remember { mutableStateOf(Offset(295f, 175f)) }

    var isFinished by remember { mutableStateOf(false) }
    var didWinAll by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetArena() {
        wave = 1
        waveTimer = 10f
        lives = 3
        invulnTimer = 0f
        playerX = 300f
        playerY = 505f
        velY = 0f
        isGrounded = true
        meteors.clear()
        floodY = 660f
        bonusStars = 0
        isFinished = false
        didWinAll = false
        rewardSent = false
        sessionId++
    }

    fun takeHit() {
        if (invulnTimer > 0f || isFinished) return
        lives -= 1
        invulnTimer = 1.4f
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (lives <= 0) {
            isFinished = true
            didWinAll = false
            if (!rewardSent) {
                rewardSent = true
                onGameCompleted(
                    GameZone.DISASTER,
                    "Bertahan hingga Gelombang $wave",
                    (wave + 1).toLong().coerceIn(2L, 4L),
                    null
                )
            }
        }
    }

    LaunchedEffect(sessionId, isFinished) {
        if (isFinished) return@LaunchedEffect
        var lastNanos = 0L
        while (!isFinished) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos

                if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

                waveTimer -= dt
                if (waveTimer <= 0f) {
                    if (wave < 3) {
                        wave += 1
                        waveTimer = 10f
                        meteors.clear()
                    } else {
                        isFinished = true
                        didWinAll = true
                        if (!rewardSent) {
                            rewardSent = true
                            val totalStars = (5 + if (bonusStars >= 2) 1 else 0).toLong()
                            onGameCompleted(
                                GameZone.DISASTER,
                                "Selamat dari 3 Bencana!",
                                totalStars,
                                PandaSticker.DISASTER_HERO
                            )
                        }
                        return@withFrameNanos
                    }
                }

                // Movement & Cyclone push in Wave 3
                val windPush = if (wave == 3) 48f else 0f
                val moveDir = (if (moveRight) 1f else 0f) - (if (moveLeft) 1f else 0f)
                playerX = (playerX + (moveDir * 270f + windPush) * dt).coerceIn(24f, 576f)

                if (jumpQueued && isGrounded) {
                    velY = -610f
                    isGrounded = false
                    jumpQueued = false
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                val prevBottom = playerY + 46f
                velY = (velY + 1350f * dt).coerceAtMost(850f)
                playerY += velY * dt
                val newBottom = playerY + 46f

                isGrounded = false
                for ((px, py, pw) in platforms) {
                    if (playerX + 18f > px && playerX - 18f < px + pw && velY >= 0f && prevBottom <= py + 16f && newBottom >= py) {
                        playerY = py - 46f
                        velY = 0f
                        isGrounded = true
                    }
                }

                // Wave-specific hazards
                when (wave) {
                    1, 3 -> {
                        spawnAccum += dt
                        val interval = if (wave == 1) 0.72f else 0.65f
                        if (spawnAccum >= interval) {
                            spawnAccum = 0f
                            meteors.add(
                                FallingMeteor(
                                    x = Random.nextFloat() * 520f + 40f,
                                    y = -30f,
                                    speed = if (wave == 1) 275f else 315f
                                )
                            )
                        }
                    }
                }

                val mIter = meteors.listIterator()
                while (mIter.hasNext()) {
                    val m = mIter.next()
                    m.y += m.speed * dt
                    val hitPlayer = abs(m.x - playerX) < (m.radius + 16f) && abs(m.y - (playerY + 23f)) < (m.radius + 18f)
                    if (hitPlayer) {
                        mIter.remove()
                        takeHit()
                    } else if (m.y > 600f) {
                        mIter.remove()
                    }
                }

                // Wave 2: Flood rises up to y = 395 (player must climb!)
                floodY = if (wave == 2) {
                    val progress = (10f - waveTimer) / 10f
                    640f - progress * 255f
                } else {
                    (floodY + 200f * dt).coerceAtMost(660f)
                }
                if (wave == 2 && playerY + 42f > floodY) {
                    takeHit()
                }

                // Collectible bonus star
                if (abs(playerX - bonusStarPos.x) < 32f && abs((playerY + 23f) - bonusStarPos.y) < 32f) {
                    bonusStars += 1
                    bonusStarPos = Offset(
                        Random.nextFloat() * 440f + 80f,
                        listOf(175f, 285f, 400f).random()
                    )
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    val waveTitle = when (wave) {
        1 -> "Gelombang 1: Hujan Meteor!"
        2 -> "Gelombang 2: Banjir Naik! Panjat Menara!"
        else -> "Gelombang 3: Angin Topan & Meteor!"
    }

    val skyColors = when (wave) {
        1 -> listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFFDE68A))
        2 -> listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFFBAE6FD))
        else -> listOf(Color(0xFF334155), Color(0xFF475569), Color(0xFFCBD5E1))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(skyColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width / 600f
            val scaleY = size.height / 720f

            // Platforms (Tower Island)
            platforms.forEachIndexed { idx, (px, py, pw) ->
                val col = if (idx == 0) Color(0xFF22C55E) else Color(0xFFD97706)
                drawRoundRect(
                    color = col,
                    topLeft = Offset(px * scaleX, py * scaleY),
                    size = Size(pw * scaleX, 24f * scaleY),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }

            // Bonus collectible star
            drawStar(Offset(bonusStarPos.x * scaleX, bonusStarPos.y * scaleY), 18f * scaleX, StarYellow)

            // Meteors
            meteors.forEach { m ->
                drawCircle(Color(0x66EF4444), m.radius * 1.35f * scaleX, Offset(m.x * scaleX, m.y * scaleY))
                drawCircle(LavaRed, m.radius * scaleX, Offset(m.x * scaleX, m.y * scaleY))
            }

            // Blocky Poko Player
            if (invulnTimer <= 0f || ((invulnTimer * 10).toInt() % 2 == 0)) {
                val sx = playerX * scaleX
                val sy = playerY * scaleY
                drawRoundRect(
                    color = BloxBlue,
                    topLeft = Offset(sx - 16f * scaleX, sy + 22f * scaleY),
                    size = Size(32f * scaleX, 24f * scaleY),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(sx - 18f * scaleX, sy),
                    size = Size(36f * scaleX, 26f * scaleY),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(sx - 18f * scaleX, sy),
                    size = Size(36f * scaleX, 26f * scaleY),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 2.5f)
                )
                drawCircle(Color(0xFF0F172A), 6f * scaleX, Offset(sx - 12f * scaleX, sy - 2f * scaleY))
                drawCircle(Color(0xFF0F172A), 6f * scaleX, Offset(sx + 12f * scaleX, sy - 2f * scaleY))
                drawCircle(Color(0xFF0F172A), 4f * scaleX, Offset(sx - 6f * scaleX, sy + 12f * scaleY))
                drawCircle(Color(0xFF0F172A), 4f * scaleX, Offset(sx + 6f * scaleX, sy + 12f * scaleY))
            }

            // Rising Flood Water
            if (floodY < 650f) {
                drawRect(
                    color = Color(0xAA06B6D4),
                    topLeft = Offset(0f, floodY * scaleY),
                    size = Size(size.width, size.height - floodY * scaleY)
                )
            }
        }

        // Top HUD & Disaster Alert Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("disaster_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }

                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = if (idx < lives) LavaRed else Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFF0F172A), shadowElevation = 3.dp) {
                    Text(
                        text = "${waveTimer.toInt() + 1} dtk",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = StarYellow,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LavaRed.copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(waveTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Bottom Controls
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
                DisasterHoldButton(
                    isPressed = moveLeft,
                    onPressedChange = { moveLeft = it },
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    description = "Kiri",
                    modifier = Modifier.testTag("disaster_left_btn")
                )
                DisasterHoldButton(
                    isPressed = moveRight,
                    onPressedChange = { moveRight = it },
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    description = "Kanan",
                    modifier = Modifier.testTag("disaster_right_btn")
                )
            }

            Surface(
                shape = CircleShape,
                color = BambooGreen,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) { detectTapGestures(onPress = { jumpQueued = true }) }
                    .testTag("disaster_jump_btn")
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

    if (isFinished) {
        CelebrationOverlay(
            title = if (didWinAll) "Pahlawan Bertahan Bencana!" else "Usaha Hebat!",
            subtitle = if (didWinAll) "Kamu lolos dari Hujan Meteor, Banjir, dan Angin Topan!" else "Kamu bertahan hingga Gelombang $wave!",
            starsEarned = if (didWinAll) (5 + if (bonusStars >= 2) 1 else 0) else (wave + 1).coerceIn(2, 4),
            unlockedSticker = if (didWinAll) PandaSticker.DISASTER_HERO else null,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetArena() },
            onBackHome = onBack
        )
    }
}

@Composable
private fun DisasterHoldButton(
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
            Icon(icon, contentDescription = description, tint = if (isPressed) Color.White else Color(0xFF0F172A), modifier = Modifier.size(36.dp))
        }
    }
}
