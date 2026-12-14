package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.random.Random

private enum class TrackItemKind { COIN, NITRO, CONE }

private data class TrackEntity(
    val lane: Int, // 0, 1, 2
    var y: Float,  // 0f..1f normalized screen height
    val kind: TrackItemKind
)

@Composable
fun TurboKartGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    var sessionId by remember { mutableIntStateOf(0) }
    var currentLane by remember { mutableIntStateOf(1) }
    var timeLeft by remember { mutableFloatStateOf(30f) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var nitroCharge by remember { mutableFloatStateOf(0.35f) }
    var turboTimer by remember { mutableFloatStateOf(0f) }
    var roadScroll by remember { mutableFloatStateOf(0f) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }

    val entities = remember { mutableStateListOf<TrackEntity>() }
    var isFinished by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetRace() {
        currentLane = 1
        timeLeft = 30f
        score = 0
        lives = 3
        nitroCharge = 0.35f
        turboTimer = 0f
        entities.clear()
        isFinished = false
        rewardSent = false
        sessionId++
    }

    fun finishRace(completedFull: Boolean) {
        if (isFinished) return
        isFinished = true
        if (!rewardSent) {
            rewardSent = true
            val starsEarned = when {
                completedFull && score >= 140 -> 5L
                completedFull -> 4L
                else -> 3L
            }
            onGameCompleted(
                GameZone.RACING,
                "Balap Kart Blox ($score poin)",
                starsEarned,
                if (completedFull) PandaSticker.TURBO_RACER else null
            )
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
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                timeLeft = (timeLeft - dt).coerceAtLeast(0f)
                if (timeLeft <= 0f) {
                    finishRace(true)
                    return@withFrameNanos
                }

                if (turboTimer > 0f) turboTimer = (turboTimer - dt).coerceAtLeast(0f)
                val speed = if (turboTimer > 0f) 0.92f else 0.56f
                roadScroll = (roadScroll + dt * speed * 4f) % 1f

                spawnTimer += dt
                val spawnDelay = if (turboTimer > 0f) 0.36f else 0.54f
                if (spawnTimer >= spawnDelay) {
                    spawnTimer = 0f
                    val lane = Random.nextInt(3)
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.45f -> TrackItemKind.COIN
                        roll < 0.65f -> TrackItemKind.NITRO
                        else -> TrackItemKind.CONE
                    }
                    entities.add(TrackEntity(lane = lane, y = -0.06f, kind = kind))
                }

                val iter = entities.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    val nextY = item.y + speed * dt
                    if (item.lane == currentLane && abs(nextY - 0.78f) < 0.065f) {
                        iter.remove()
                        when (item.kind) {
                            TrackItemKind.COIN -> {
                                score += if (turboTimer > 0f) 20 else 10
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind.NITRO -> {
                                nitroCharge = (nitroCharge + 0.35f).coerceAtMost(1f)
                                score += 15
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind.CONE -> {
                                if (turboTimer > 0f) {
                                    // Smash right through during Turbo!
                                    score += 25
                                } else {
                                    lives -= 1
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (lives <= 0) {
                                        finishRace(false)
                                        return@withFrameNanos
                                    }
                                }
                            }
                        }
                    } else if (nextY > 1.05f) {
                        iter.remove()
                    } else {
                        iter.set(item.copy(y = nextY))
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16A34A)) // Green roadside grass
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val roadLeft = w * 0.14f
            val roadWidth = w * 0.72f
            val laneWidth = roadWidth / 3f

            // Road surface
            drawRect(Color(0xFF334155), Offset(roadLeft, 0f), Size(roadWidth, h))
            // Curbs
            drawRect(LavaRed, Offset(roadLeft - 12f, 0f), Size(12f, h))
            drawRect(LavaRed, Offset(roadLeft + roadWidth, 0f), Size(12f, h))

            // Dashed lane dividers
            val dashSpacing = h / 6f
            for (i in -1..7) {
                val dy = (i + roadScroll) * dashSpacing
                drawRoundRect(
                    color = Color(0xFFFDE047),
                    topLeft = Offset(roadLeft + laneWidth - 4f, dy),
                    size = Size(8f, dashSpacing * 0.52f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFFFDE047),
                    topLeft = Offset(roadLeft + laneWidth * 2f - 4f, dy),
                    size = Size(8f, dashSpacing * 0.52f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // Entities (Coins, Nitro Bolts, Cones)
            entities.forEach { item ->
                val cx = roadLeft + laneWidth * (item.lane + 0.5f)
                val cy = item.y * h
                when (item.kind) {
                    TrackItemKind.COIN -> {
                        drawCircle(StarYellow, 22f, Offset(cx, cy))
                        drawCircle(HoneyGold, 13f, Offset(cx, cy))
                    }
                    TrackItemKind.NITRO -> {
                        drawCircle(ElectricCyan, 24f, Offset(cx, cy))
                        drawCircle(Color.White, 12f, Offset(cx, cy))
                    }
                    TrackItemKind.CONE -> {
                        drawRoundRect(Color(0xFFF97316), Offset(cx - 22f, cy - 18f), Size(44f, 36f), CornerRadius(10f, 10f))
                        drawRoundRect(Color.White, Offset(cx - 14f, cy - 6f), Size(28f, 10f), CornerRadius(4f, 4f))
                    }
                }
            }

            // Player Turbo Kart
            val kx = roadLeft + laneWidth * (currentLane + 0.5f)
            val ky = h * 0.78f
            if (turboTimer > 0f) {
                drawCircle(ElectricCyan.copy(alpha = 0.45f), 58f, Offset(kx, ky))
                drawCircle(HoneyGold, 22f, Offset(kx, ky + 48f))
            }
            // Wheels
            drawRoundRect(Color(0xFF0F172A), Offset(kx - 36f, ky - 26f), Size(14f, 22f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF0F172A), Offset(kx + 22f, ky - 26f), Size(14f, 22f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF0F172A), Offset(kx - 36f, ky + 12f), Size(14f, 24f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF0F172A), Offset(kx + 22f, ky + 12f), Size(14f, 24f), CornerRadius(6f, 6f))
            // Kart chassis
            drawRoundRect(
                color = if (turboTimer > 0f) ElectricCyan else BerryCoral,
                topLeft = Offset(kx - 26f, ky - 38f),
                size = Size(52f, 78f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            // Poko helmet in kart
            drawCircle(Color.White, 16f, Offset(kx, ky - 4f))
            drawCircle(Color(0xFF0F172A), 5f, Offset(kx - 10f, ky - 16f))
            drawCircle(Color(0xFF0F172A), 5f, Offset(kx + 10f, ky - 16f))
        }

        // Top HUD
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
                Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("racing_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }

                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 3.dp) {
                    Text(
                        text = "Skor: $score • ${timeLeft.toInt() + 1} dtk",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(3) { idx ->
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = if (idx < lives) LavaRed else Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Nitro Bar
            LinearProgressIndicator(
                progress = { nitroCharge },
                color = ElectricCyan,
                trackColor = Color(0x880F172A),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }

        // Steering & Nitro Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (currentLane > 0) {
                        currentLane--
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                modifier = Modifier
                    .size(70.dp)
                    .testTag("racing_left_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Jalur Kiri", modifier = Modifier.size(34.dp))
            }

            Button(
                onClick = {
                    if (nitroCharge >= 0.99f) {
                        nitroCharge = 0f
                        turboTimer = 4.0f
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                enabled = nitroCharge >= 0.99f,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (turboTimer > 0f) HoneyGold else ElectricCyan),
                modifier = Modifier
                    .height(60.dp)
                    .testTag("racing_nitro_btn")
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (turboTimer > 0f) "TURBO!" else if (nitroCharge >= 0.99f) "AKTIFKAN NITRO" else "NITRO ${(nitroCharge * 100).toInt()}%",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Button(
                onClick = {
                    if (currentLane < 2) {
                        currentLane++
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                modifier = Modifier
                    .size(70.dp)
                    .testTag("racing_right_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Jalur Kanan", modifier = Modifier.size(34.dp))
            }
        }
    }

    if (isFinished) {
        val wonFull = lives > 0
        CelebrationOverlay(
            title = if (wonFull) "Pembalap Turbo Juara!" else "Balapan Seru!",
            subtitle = "Kamu meraih skor $score di lintasan Balap Kart Blox!",
            starsEarned = if (wonFull && score >= 140) 5 else if (wonFull) 4 else 3,
            unlockedSticker = if (wonFull) PandaSticker.TURBO_RACER else null,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetRace() },
            onBackHome = onBack
        )
    }
}
