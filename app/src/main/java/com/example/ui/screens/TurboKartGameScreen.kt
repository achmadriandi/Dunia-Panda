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
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.GameSoundEffects
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.darken
import com.example.ui.components.drawStar
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class TrackItemKind3D { COIN, NITRO, CONE }

private data class TrackEntity3D(
    val lane: Int, // 0, 1, 2
    var z: Float,  // 28f (horizon) down to 0.8f (near camera)
    val kind: TrackItemKind3D
)

@Composable
fun TurboKartGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit,
    outfitColor: OutfitColor = OutfitColor.OCEAN
) {
    val haptics = LocalHapticFeedback.current

    var sessionId by remember { mutableIntStateOf(0) }
    var currentLane by remember { mutableIntStateOf(1) }
    var smoothLaneX by remember { mutableFloatStateOf(0f) } // -1f..1f
    var timeLeft by remember { mutableFloatStateOf(42f) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var nitroCharge by remember { mutableFloatStateOf(0.4f) }
    var turboTimer by remember { mutableFloatStateOf(0f) }
    var roadScroll by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }

    val entities = remember { mutableStateListOf<TrackEntity3D>() }
    var isFinished by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetRace() {
        currentLane = 1
        smoothLaneX = 0f
        timeLeft = 42f
        score = 0
        lives = 3
        nitroCharge = 0.4f
        turboTimer = 0f
        entities.clear()
        isFinished = false
        rewardSent = false
        sessionId++
    }

    fun finishRace(completedFull: Boolean) {
        if (isFinished) return
        isFinished = true
        if (completedFull) GameSoundEffects.playVictory() else GameSoundEffects.playHit()
        if (!rewardSent) {
            rewardSent = true
            val starsEarned = when {
                completedFull && score >= 140 -> 5L
                completedFull -> 4L
                else -> 3L
            }
            onGameCompleted(
                GameZone.RACING,
                "Balap Kart 3D ($score poin)",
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
                animTime += dt

                timeLeft = (timeLeft - dt).coerceAtLeast(0f)
                if (timeLeft <= 0f) {
                    finishRace(true)
                    return@withFrameNanos
                }

                // Smooth lateral steering
                val targetLaneX = (currentLane - 1).toFloat()
                smoothLaneX += (targetLaneX - smoothLaneX) * (dt * 12f).coerceAtMost(1f)

                if (turboTimer > 0f) turboTimer = (turboTimer - dt).coerceAtLeast(0f)
                val speedZ = if (turboTimer > 0f) 24f else 14.5f
                roadScroll = (roadScroll + dt * speedZ * 0.45f) % 2f

                spawnTimer += dt
                val spawnDelay = if (turboTimer > 0f) 0.34f else 0.52f
                if (spawnTimer >= spawnDelay) {
                    spawnTimer = 0f
                    val lane = Random.nextInt(3)
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.46f -> TrackItemKind3D.COIN
                        roll < 0.66f -> TrackItemKind3D.NITRO
                        else -> TrackItemKind3D.CONE
                    }
                    entities.add(TrackEntity3D(lane = lane, z = 26f, kind = kind))
                }

                val iter = entities.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    val nextZ = item.z - speedZ * dt
                    val itemLaneX = (item.lane - 1).toFloat()
                    if (nextZ in 1.6f..3.1f && abs(itemLaneX - smoothLaneX) < 0.46f) {
                        iter.remove()
                        when (item.kind) {
                            TrackItemKind3D.COIN -> {
                                score += if (turboTimer > 0f) 20 else 10
                                GameSoundEffects.playCoin()
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind3D.NITRO -> {
                                nitroCharge = (nitroCharge + 0.35f).coerceAtMost(1f)
                                score += 15
                                GameSoundEffects.playCheckpoint()
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind3D.CONE -> {
                                if (turboTimer > 0f) {
                                    score += 25
                                    GameSoundEffects.playCoin()
                                } else {
                                    lives -= 1
                                    GameSoundEffects.playHit()
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (lives <= 0) {
                                        finishRace(false)
                                        return@withFrameNanos
                                    }
                                }
                            }
                        }
                    } else if (nextZ < 0.6f) {
                        iter.remove()
                    } else {
                        iter.set(item.copy(z = nextZ))
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16A34A))
    ) {
        // 3D Perspective Chase-Cam Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.28f
            val vanishX = w * 0.5f - smoothLaneX * (w * 0.04f)

            // Perspective projection helper: worldX (-1.8..1.8), worldZ (1..28), worldY (height)
            fun proj(wx: Float, wy: Float, wz: Float): Offset {
                val invZ = 1.65f / wz.coerceAtLeast(0.6f)
                val sx = vanishX + wx * w * 0.46f * invZ
                val sy = horizonY + (2.05f - wy) * h * 0.40f * invZ
                return Offset(sx, sy)
            }

            // 1. Sky + Sun + Distant Blocky Mountains
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (turboTimer > 0f) {
                        listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFA5F3FC))
                    } else {
                        listOf(Color(0xFF38BDF8), Color(0xFF7DD3FC), Color(0xFFE0F2FE))
                    }
                ),
                topLeft = Offset.Zero,
                size = Size(w, horizonY + 8f)
            )
            drawCircle(StarYellow.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(w * 0.80f, h * 0.14f))
            // Drifting blocky clouds
            for (c in 0..3) {
                val cx = ((w * (0.15f + c * 0.25f) + animTime * 18f) % (w + 120f)) - 60f
                val cy = h * (0.09f + (c % 2) * 0.06f)
                drawRect(Color.White.copy(alpha = 0.78f), Offset(cx, cy), Size(w * 0.16f, h * 0.032f))
                drawRect(Color.White.copy(alpha = 0.85f), Offset(cx + w * 0.03f, cy - h * 0.018f), Size(w * 0.10f, h * 0.022f))
            }

            // Blocky Roblox hills at horizon
            val hills = Path().apply {
                moveTo(0f, horizonY)
                lineTo(w * 0.14f, horizonY - h * 0.08f)
                lineTo(w * 0.28f, horizonY)
                lineTo(w * 0.44f, horizonY - h * 0.11f)
                lineTo(w * 0.62f, horizonY)
                lineTo(w * 0.78f, horizonY - h * 0.07f)
                lineTo(w, horizonY)
                close()
            }
            drawPath(hills, Color(0xFF10B981).copy(alpha = 0.55f))

            // 2. Ground Grass below horizon
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // 3. Perspective 3D Highway Strips
            val segments = 22
            for (i in 0 until segments) {
                val zNear = 1.0f + i * 1.15f
                val zFar = zNear + 1.15f
                val isAlt = ((i + roadScroll.toInt()) % 2 == 0)

                val lFar = proj(-1.42f, 0f, zFar)
                val rFar = proj(1.42f, 0f, zFar)
                val rNear = proj(1.42f, 0f, zNear)
                val lNear = proj(-1.42f, 0f, zNear)

                // Asphalt quad
                val roadQuad = Path().apply {
                    moveTo(lFar.x, lFar.y); lineTo(rFar.x, rFar.y)
                    lineTo(rNear.x, rNear.y); lineTo(lNear.x, lNear.y); close()
                }
                drawPath(roadQuad, if (isAlt) Color(0xFF334155) else Color(0xFF3E4C5E))

                // Red/White striped curbs
                val cLFar = proj(-1.58f, 0f, zFar)
                val cLNear = proj(-1.58f, 0f, zNear)
                val curbLeft = Path().apply {
                    moveTo(cLFar.x, cLFar.y); lineTo(lFar.x, lFar.y)
                    lineTo(lNear.x, lNear.y); lineTo(cLNear.x, cLNear.y); close()
                }
                drawPath(curbLeft, if (isAlt) LavaRed else Color.White)

                val cRFar = proj(1.58f, 0f, zFar)
                val cRNear = proj(1.58f, 0f, zNear)
                val curbRight = Path().apply {
                    moveTo(rFar.x, rFar.y); lineTo(cRFar.x, cRFar.y)
                    lineTo(cRNear.x, cRNear.y); lineTo(rNear.x, rNear.y); close()
                }
                drawPath(curbRight, if (isAlt) LavaRed else Color.White)

                // Dashed yellow lane dividers
                if (isAlt) {
                    for (divX in listOf(-0.47f, 0.47f)) {
                        val dL = proj(divX - 0.04f, 0.01f, zFar)
                        val dR = proj(divX + 0.04f, 0.01f, zFar)
                        val dRN = proj(divX + 0.04f, 0.01f, zNear)
                        val dLN = proj(divX - 0.04f, 0.01f, zNear)
                        val dash = Path().apply {
                            moveTo(dL.x, dL.y); lineTo(dR.x, dR.y)
                            lineTo(dRN.x, dRN.y); lineTo(dLN.x, dLN.y); close()
                        }
                        drawPath(dash, Color(0xFFFDE047))
                    }
                }
            }

            // 4. Roadside 3D Blocky Trees (Oak, Pine, Sakura, Bamboo) rushing past with wind sway
            val treeStep = 2.6f
            for (k in 0..9) {
                val z = ((26f - k * treeStep - roadScroll * 1.75f) % 26f).let { if (it < 1.3f) it + 25f else it }
                val scale = (1.65f / z).coerceIn(0.05f, 1.4f)
                val leftPos = proj(-2.22f, 0f, z)
                val rightPos = proj(2.22f, 0f, z)
                drawPerspTree(leftPos, w * 0.17f * scale, animTime, k)
                drawPerspTree(rightPos, w * 0.17f * scale, animTime, k + 2)
                if (k % 2 == 0) {
                    val outerLeft = proj(-3.45f, 0f, z)
                    val outerRight = proj(3.45f, 0f, z)
                    drawPerspTree(outerLeft, w * 0.20f * scale, animTime, k + 1)
                    drawPerspTree(outerRight, w * 0.20f * scale, animTime, k + 3)
                }
            }

            // 5. 3D Track Entities sorted far-to-near
            entities.sortedByDescending { it.z }.forEach { item ->
                val laneWx = (item.lane - 1) * 0.94f
                val basePt = proj(laneWx, 0f, item.z)
                val sc = (1.65f / item.z).coerceIn(0.06f, 1.3f)
                val objR = w * 0.075f * sc

                when (item.kind) {
                    TrackItemKind3D.COIN -> {
                        val floatPt = proj(laneWx, 0.42f, item.z)
                        drawOval(Color(0x44000000), Offset(basePt.x - objR * 0.8f, basePt.y - objR * 0.25f), Size(objR * 1.6f, objR * 0.5f))
                        drawCircle(StarYellow.copy(alpha = 0.28f), objR * 1.4f, floatPt)
                        drawStar(floatPt, objR, StarYellow)
                    }
                    TrackItemKind3D.NITRO -> {
                        val floatPt = proj(laneWx, 0.45f, item.z)
                        drawOval(Color(0x44000000), Offset(basePt.x - objR * 0.8f, basePt.y - objR * 0.25f), Size(objR * 1.6f, objR * 0.5f))
                        drawPerspBlock(floatPt, objR * 1.2f, objR * 1.5f, ElectricCyan)
                    }
                    TrackItemKind3D.CONE -> {
                        drawOval(Color(0x44000000), Offset(basePt.x - objR, basePt.y - objR * 0.3f), Size(objR * 2f, objR * 0.6f))
                        drawPerspBlock(Offset(basePt.x, basePt.y - objR * 0.7f), objR * 1.5f, objR * 1.5f, Color(0xFFF97316))
                        drawRect(Color.White, Offset(basePt.x - objR * 0.65f, basePt.y - objR * 0.9f), Size(objR * 1.3f, objR * 0.32f))
                    }
                }
            }

            // 6. 3D Blocky Player Poko Kart in foreground (z = 2.0f)
            val kartBase = proj(smoothLaneX * 0.94f, 0f, 2.05f)
            val kw = w * 0.19f
            val kh = w * 0.11f
            val bodyColor = if (turboTimer > 0f) ElectricCyan else Color(outfitColor.primaryHex)

            // Ground shadow
            drawOval(Color(0x55000000), Offset(kartBase.x - kw * 0.62f, kartBase.y - kh * 0.25f), Size(kw * 1.24f, kh * 0.7f))

            // Turbo exhaust flames
            if (turboTimer > 0f) {
                drawCircle(HoneyGold.copy(alpha = 0.75f), kw * 0.26f, Offset(kartBase.x - kw * 0.22f, kartBase.y + kh * 0.12f))
                drawCircle(HoneyGold.copy(alpha = 0.75f), kw * 0.26f, Offset(kartBase.x + kw * 0.22f, kartBase.y + kh * 0.12f))
            }

            // 4 Chunky 3D Kart Tires
            drawPerspBlock(Offset(kartBase.x - kw * 0.48f, kartBase.y - kh * 0.2f), kw * 0.24f, kh * 0.75f, Color(0xFF0F172A))
            drawPerspBlock(Offset(kartBase.x + kw * 0.48f, kartBase.y - kh * 0.2f), kw * 0.24f, kh * 0.75f, Color(0xFF0F172A))

            // 3D Kart Chassis
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 0.35f), kw * 0.92f, kh * 0.75f, bodyColor)
            // Rear spoiler
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 0.85f), kw * 0.86f, kh * 0.24f, Color(outfitColor.accentHex))

            // Blocky 3D Poko Driver inside Kart
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 1.25f), kw * 0.42f, kw * 0.40f, Color(0xFFFFFEFA))
            // Panda ears on top
            drawPerspBlock(Offset(kartBase.x - kw * 0.15f, kartBase.y - kh * 1.65f), kw * 0.12f, kw * 0.12f, Color(0xFF1E293B))
            drawPerspBlock(Offset(kartBase.x + kw * 0.15f, kartBase.y - kh * 1.65f), kw * 0.12f, kw * 0.12f, Color(0xFF1E293B))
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp) {
                        IconButton(
                            onClick = { GameSoundEffects.toggleMute() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("racing_sound_button")
                        ) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara"
                            )
                        }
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
            }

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
                        GameSoundEffects.playTap()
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
                        GameSoundEffects.playBounce()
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
                        GameSoundEffects.playTap()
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
            title = if (wonFull) "Pembalap Turbo 3D Juara!" else "Balapan 3D Seru!",
            subtitle = "Kamu meraih skor $score di sirkuit 3D Balap Kart Blox!",
            starsEarned = if (wonFull && score >= 140) 5 else if (wonFull) 4 else 3,
            unlockedSticker = if (wonFull) PandaSticker.TURBO_RACER else null,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetRace() },
            onBackHome = onBack
        )
    }
}

private fun DrawScope.drawPerspBlock(center: Offset, w: Float, h: Float, color: Color) {
    // 3D top cap + shaded front face for perspective highway objects
    val topH = h * 0.25f
    drawRect(color.darken(0.18f), Offset(center.x - w * 0.5f, center.y - h * 0.5f), Size(w, h))
    val cap = Path().apply {
        moveTo(center.x - w * 0.42f, center.y - h * 0.5f - topH)
        lineTo(center.x + w * 0.42f, center.y - h * 0.5f - topH)
        lineTo(center.x + w * 0.5f, center.y - h * 0.5f)
        lineTo(center.x - w * 0.5f, center.y - h * 0.5f)
        close()
    }
    drawPath(cap, color)
}

private fun DrawScope.drawPerspTree(base: Offset, size: Float, animTime: Float, kindIndex: Int) {
    val sway = sin(animTime * 2.8f + kindIndex * 1.1f) * size * 0.07f
    val kind = kindIndex % 3
    drawRect(Color(0xFF92400E), Offset(base.x - size * 0.14f, base.y - size * 0.65f), Size(size * 0.28f, size * 0.65f))
    val c1 = when (kind) {
        0 -> Color(0xFF22C55E)
        1 -> Color(0xFF15803D)
        else -> Color(0xFFF472B6) // Sakura
    }
    val c2 = when (kind) {
        0 -> Color(0xFF4ADE80)
        1 -> Color(0xFF22C55E)
        else -> Color(0xFFFBCFE8)
    }
    drawPerspBlock(Offset(base.x + sway * 0.6f, base.y - size * 0.95f), size * 0.95f, size * 0.65f, c1)
    drawPerspBlock(Offset(base.x + sway, base.y - size * 1.48f), size * 0.65f, size * 0.45f, c2)
}
