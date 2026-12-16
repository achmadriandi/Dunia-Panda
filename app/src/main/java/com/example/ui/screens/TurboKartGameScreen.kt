package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class TrackItemKind3D { COIN, NITRO, CONE, SHIELD, MAGNET, RIVAL_KART }

private data class TrackEntity3D(
    val lane: Int, // 0, 1, 2
    var z: Float,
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
    var smoothLaneX by remember { mutableFloatStateOf(0f) }
    var timeLeft by remember { mutableFloatStateOf(45f) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var comboTimer by remember { mutableFloatStateOf(0f) }
    var lives by remember { mutableIntStateOf(3) }
    var nitroCharge by remember { mutableFloatStateOf(0.5f) }
    var turboTimer by remember { mutableFloatStateOf(0f) }
    var shieldActive by remember { mutableStateOf(false) }
    var magnetTimer by remember { mutableFloatStateOf(0f) }
    var shakeTimer by remember { mutableFloatStateOf(0f) }
    var roadScroll by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }
    var statusPopup by remember { mutableStateOf<String?>(null) }
    var statusPopupTimer by remember { mutableFloatStateOf(0f) }

    val entities = remember { mutableStateListOf<TrackEntity3D>() }
    var isFinished by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun steer(delta: Int) {
        val next = (currentLane + delta).coerceIn(0, 2)
        if (next != currentLane) {
            currentLane = next
            GameSoundEffects.playTap()
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun resetRace() {
        currentLane = 1
        smoothLaneX = 0f
        timeLeft = 45f
        score = 0
        combo = 0
        comboTimer = 0f
        lives = 3
        nitroCharge = 0.5f
        turboTimer = 0f
        shieldActive = false
        magnetTimer = 0f
        shakeTimer = 0f
        statusPopup = null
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
                completedFull && score >= 180 -> 5L
                completedFull -> 4L
                else -> 3L
            }
            onGameCompleted(
                GameZone.RACING,
                "Balap Kart Neon 3D ($score poin)",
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

                val targetLaneX = (currentLane - 1).toFloat()
                smoothLaneX += (targetLaneX - smoothLaneX) * (dt * 14f).coerceAtMost(1f)

                if (turboTimer > 0f) turboTimer = (turboTimer - dt).coerceAtLeast(0f)
                if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
                if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
                if (statusPopupTimer > 0f) {
                    statusPopupTimer -= dt
                    if (statusPopupTimer <= 0f) statusPopup = null
                }
                if (comboTimer > 0f) {
                    comboTimer -= dt
                    if (comboTimer <= 0f) combo = 0
                }

                val speedZ = if (turboTimer > 0f) 27f else 16.5f
                roadScroll = (roadScroll + dt * speedZ * 0.48f) % 2f

                spawnTimer += dt
                val spawnDelay = if (turboTimer > 0f) 0.30f else 0.46f
                if (spawnTimer >= spawnDelay) {
                    spawnTimer = 0f
                    val lane = Random.nextInt(3)
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.40f -> TrackItemKind3D.COIN
                        roll < 0.58f -> TrackItemKind3D.NITRO
                        roll < 0.64f -> TrackItemKind3D.SHIELD
                        roll < 0.70f -> TrackItemKind3D.MAGNET
                        roll < 0.78f -> TrackItemKind3D.RIVAL_KART
                        else -> TrackItemKind3D.CONE
                    }
                    entities.add(TrackEntity3D(lane = lane, z = 26f, kind = kind))
                }

                val iter = entities.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    val entitySpeed = if (item.kind == TrackItemKind3D.RIVAL_KART) speedZ * 0.65f else speedZ
                    val nextZ = item.z - entitySpeed * dt
                    val itemLaneX = (item.lane - 1).toFloat()
                    val magnetPull = magnetTimer > 0f && item.kind == TrackItemKind3D.COIN && nextZ < 6.5f
                    val hitDist = if (magnetPull) 2.5f else 0.48f

                    if (nextZ in 1.5f..3.2f && abs(itemLaneX - smoothLaneX) < hitDist) {
                        iter.remove()
                        when (item.kind) {
                            TrackItemKind3D.COIN -> {
                                combo = (combo + 1).coerceAtMost(5)
                                comboTimer = 3.6f
                                val mult = if (turboTimer > 0f) 2 else 1
                                score += 10 * combo * mult
                                GameSoundEffects.playCoin()
                                if (combo >= 3) {
                                    statusPopup = "COMBO x$combo!"
                                    statusPopupTimer = 1.2f
                                }
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind3D.NITRO -> {
                                nitroCharge = (nitroCharge + 0.36f).coerceAtMost(1f)
                                score += 15
                                GameSoundEffects.playCheckpoint()
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            TrackItemKind3D.SHIELD -> {
                                shieldActive = true
                                score += 20
                                statusPopup = "PERISAI AKTIF!"
                                statusPopupTimer = 1.5f
                                GameSoundEffects.playUpgrade()
                            }
                            TrackItemKind3D.MAGNET -> {
                                magnetTimer = 6.5f
                                score += 20
                                statusPopup = "MAGNET KOIN 6 DETIK!"
                                statusPopupTimer = 1.5f
                                GameSoundEffects.playUpgrade()
                            }
                            TrackItemKind3D.CONE, TrackItemKind3D.RIVAL_KART -> {
                                if (turboTimer > 0f) {
                                    score += 35
                                    statusPopup = "SALIP TURBO +35!"
                                    statusPopupTimer = 1.1f
                                    GameSoundEffects.playCoin()
                                } else if (shieldActive) {
                                    shieldActive = false
                                    shakeTimer = 0.2f
                                    statusPopup = "PERISAI MENAHAN TABRAKAN!"
                                    statusPopupTimer = 1.4f
                                    GameSoundEffects.playBounce()
                                } else {
                                    lives -= 1
                                    combo = 0
                                    shakeTimer = 0.35f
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
                        if (item.kind == TrackItemKind3D.RIVAL_KART) {
                            score += 25
                        }
                        iter.remove()
                    } else {
                        iter.set(item.copy(z = nextZ))
                    }
                }
            }
        }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum > 68f) {
                            steer(1)
                            dragAccum = 0f
                        } else if (dragAccum < -68f) {
                            steer(-1)
                            dragAccum = 0f
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shakeOffset = if (shakeTimer > 0f) sin(animTime * 65f) * 14f else 0f
            val horizonY = h * 0.28f
            val vanishX = w * 0.5f - smoothLaneX * (w * 0.045f) + shakeOffset

            fun proj(wx: Float, wy: Float, wz: Float): Offset {
                val invZ = 1.65f / wz.coerceAtLeast(0.6f)
                val sx = vanishX + wx * w * 0.46f * invZ
                val sy = horizonY + (2.05f - wy) * h * 0.40f * invZ
                return Offset(sx, sy)
            }

            // 1. Cyber Sunset / Neon Arcade Sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (turboTimer > 0f) {
                        listOf(Color(0xFF0F172A), Color(0xFF0284C7), Color(0xFF22D3EE))
                    } else {
                        listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFFEC4899))
                    }
                ),
                topLeft = Offset.Zero,
                size = Size(w, horizonY + 8f)
            )
            // Neon Sunset Grid Sun
            drawCircle(
                brush = Brush.verticalGradient(listOf(StarYellow, Color(0xFFF43F5E))),
                radius = w * 0.11f,
                center = Offset(w * 0.5f + shakeOffset * 0.3f, horizonY - h * 0.05f)
            )

            // Futuristic City Silhouette at Horizon
            for (b in 0..9) {
                val bx = w * (b * 0.11f - 0.02f)
                val bh = h * (0.05f + ((b * 37) % 7) * 0.015f)
                drawRect(Color(0xFF1E1B4B), Offset(bx, horizonY - bh), Size(w * 0.09f, bh))
                drawRect(ElectricCyan.copy(alpha = 0.45f), Offset(bx + 6f, horizonY - bh + 6f), Size(w * 0.02f, bh * 0.5f))
            }

            // 2. Ground Cyber Meadow
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // 3. Neon 3D Highway Strips
            val segments = 22
            for (i in 0 until segments) {
                val zNear = 1.0f + i * 1.15f
                val zFar = zNear + 1.15f
                val isAlt = ((i + roadScroll.toInt()) % 2 == 0)

                val lFar = proj(-1.44f, 0f, zFar)
                val rFar = proj(1.44f, 0f, zFar)
                val rNear = proj(1.44f, 0f, zNear)
                val lNear = proj(-1.44f, 0f, zNear)

                val roadQuad = Path().apply {
                    moveTo(lFar.x, lFar.y); lineTo(rFar.x, rFar.y)
                    lineTo(rNear.x, rNear.y); lineTo(lNear.x, lNear.y); close()
                }
                drawPath(roadQuad, if (isAlt) Color(0xFF1E293B) else Color(0xFF273449))

                val cLFar = proj(-1.60f, 0f, zFar)
                val cLNear = proj(-1.60f, 0f, zNear)
                val curbLeft = Path().apply {
                    moveTo(cLFar.x, cLFar.y); lineTo(lFar.x, lFar.y)
                    lineTo(lNear.x, lNear.y); lineTo(cLNear.x, cLNear.y); close()
                }
                drawPath(curbLeft, if (isAlt) ElectricCyan else Color(0xFFEC4899))

                val cRFar = proj(1.60f, 0f, zFar)
                val cRNear = proj(1.60f, 0f, zNear)
                val curbRight = Path().apply {
                    moveTo(rFar.x, rFar.y); lineTo(cRFar.x, cRFar.y)
                    lineTo(cRNear.x, cRNear.y); lineTo(rNear.x, rNear.y); close()
                }
                drawPath(curbRight, if (isAlt) ElectricCyan else Color(0xFFEC4899))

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

            // 4. Roadside Neon Light Arches & Trees
            val treeStep = 2.6f
            for (k in 0..9) {
                val z = ((26f - k * treeStep - roadScroll * 1.75f) % 26f).let { if (it < 1.3f) it + 25f else it }
                val scale = (1.65f / z).coerceIn(0.05f, 1.4f)
                val leftPos = proj(-2.22f, 0f, z)
                val rightPos = proj(2.22f, 0f, z)
                drawPerspTree(leftPos, w * 0.16f * scale, animTime, k)
                drawPerspTree(rightPos, w * 0.16f * scale, animTime, k + 2)
            }

            // 5. Entities sorted far-to-near
            entities.sortedByDescending { it.z }.forEach { item ->
                val laneWx = (item.lane - 1) * 0.94f
                val basePt = proj(laneWx, 0f, item.z)
                val sc = (1.65f / item.z).coerceIn(0.06f, 1.3f)
                val objR = w * 0.075f * sc

                when (item.kind) {
                    TrackItemKind3D.COIN -> {
                        val floatPt = proj(laneWx, 0.42f, item.z)
                        drawOval(Color(0x44000000), Offset(basePt.x - objR * 0.8f, basePt.y - objR * 0.25f), Size(objR * 1.6f, objR * 0.5f))
                        drawCircle(StarYellow.copy(alpha = 0.35f), objR * 1.45f, floatPt)
                        drawStar(floatPt, objR, StarYellow)
                    }
                    TrackItemKind3D.NITRO -> {
                        val floatPt = proj(laneWx, 0.45f, item.z)
                        drawCircle(ElectricCyan.copy(alpha = 0.35f), objR * 1.45f, floatPt)
                        drawPerspBlock(floatPt, objR * 1.25f, objR * 1.55f, ElectricCyan)
                    }
                    TrackItemKind3D.SHIELD -> {
                        val floatPt = proj(laneWx, 0.46f, item.z)
                        drawCircle(BambooGreen.copy(alpha = 0.35f), objR * 1.5f, floatPt)
                        drawCircle(BambooGreen, objR * 0.95f, floatPt)
                        drawCircle(Color.White, objR * 0.95f, floatPt, style = Stroke(width = 3f))
                    }
                    TrackItemKind3D.MAGNET -> {
                        val floatPt = proj(laneWx, 0.46f, item.z)
                        drawCircle(GrapePurple.copy(alpha = 0.35f), objR * 1.5f, floatPt)
                        drawPerspBlock(floatPt, objR * 1.2f, objR * 1.2f, Color(0xFFEC4899))
                    }
                    TrackItemKind3D.RIVAL_KART -> {
                        drawOval(Color(0x55000000), Offset(basePt.x - objR * 1.1f, basePt.y - objR * 0.35f), Size(objR * 2.2f, objR * 0.7f))
                        drawPerspBlock(Offset(basePt.x, basePt.y - objR * 0.55f), objR * 1.9f, objR * 1.1f, Color(0xFFEF4444))
                        drawPerspBlock(Offset(basePt.x, basePt.y - objR * 1.2f), objR * 0.95f, objR * 0.85f, Color(0xFFCBD5E1))
                    }
                    TrackItemKind3D.CONE -> {
                        drawOval(Color(0x44000000), Offset(basePt.x - objR, basePt.y - objR * 0.3f), Size(objR * 2f, objR * 0.6f))
                        drawPerspBlock(Offset(basePt.x, basePt.y - objR * 0.7f), objR * 1.5f, objR * 1.5f, Color(0xFFF97316))
                        drawRect(Color.White, Offset(basePt.x - objR * 0.65f, basePt.y - objR * 0.9f), Size(objR * 1.3f, objR * 0.32f))
                    }
                }
            }

            // 6. Player Kart + Shield Bubble / Magnet Ring / Turbo Speedlines
            val kartBase = proj(smoothLaneX * 0.94f, 0f, 2.05f)
            val kw = w * 0.19f
            val kh = w * 0.11f
            val bodyColor = if (turboTimer > 0f) ElectricCyan else Color(outfitColor.primaryHex)

            drawOval(Color(0x55000000), Offset(kartBase.x - kw * 0.62f, kartBase.y - kh * 0.25f), Size(kw * 1.24f, kh * 0.7f))

            if (turboTimer > 0f) {
                drawCircle(HoneyGold.copy(alpha = 0.8f), kw * 0.28f, Offset(kartBase.x - kw * 0.22f, kartBase.y + kh * 0.14f))
                drawCircle(HoneyGold.copy(alpha = 0.8f), kw * 0.28f, Offset(kartBase.x + kw * 0.22f, kartBase.y + kh * 0.14f))
                for (s in 0..7) {
                    val sx = if (s % 2 == 0) w * (0.04f + s * 0.02f) else w * (0.96f - s * 0.02f)
                    val sy = ((animTime * 900f + s * 140f) % h)
                    drawLine(ElectricCyan.copy(alpha = 0.45f), Offset(sx, sy), Offset(sx, sy + 70f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }

            drawPerspBlock(Offset(kartBase.x - kw * 0.48f, kartBase.y - kh * 0.2f), kw * 0.24f, kh * 0.75f, Color(0xFF0F172A))
            drawPerspBlock(Offset(kartBase.x + kw * 0.48f, kartBase.y - kh * 0.2f), kw * 0.24f, kh * 0.75f, Color(0xFF0F172A))
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 0.35f), kw * 0.92f, kh * 0.75f, bodyColor)
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 0.85f), kw * 0.86f, kh * 0.24f, Color(outfitColor.accentHex))
            drawPerspBlock(Offset(kartBase.x, kartBase.y - kh * 1.25f), kw * 0.42f, kw * 0.40f, Color(0xFFFFFEFA))
            drawPerspBlock(Offset(kartBase.x - kw * 0.15f, kartBase.y - kh * 1.65f), kw * 0.12f, kw * 0.12f, Color(0xFF1E293B))
            drawPerspBlock(Offset(kartBase.x + kw * 0.15f, kartBase.y - kh * 1.65f), kw * 0.12f, kw * 0.12f, Color(0xFF1E293B))

            if (shieldActive) {
                drawCircle(BambooGreen.copy(alpha = 0.22f), kw * 0.78f, Offset(kartBase.x, kartBase.y - kh * 0.7f))
                drawCircle(BambooGreen, kw * 0.78f, Offset(kartBase.x, kartBase.y - kh * 0.7f), style = Stroke(width = 4f))
            }
            if (magnetTimer > 0f) {
                drawCircle(Color(0xFFEC4899).copy(alpha = 0.5f), kw * 0.96f, Offset(kartBase.x, kartBase.y - kh * 0.6f), style = Stroke(width = 3f))
            }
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
                Surface(shape = CircleShape, color = Color(0xCC0F172A), shadowElevation = 3.dp) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("racing_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                }

                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xCC0F172A), shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Skor $score • ${timeLeft.toInt() + 1}s",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (combo >= 2) {
                            Surface(shape = RoundedCornerShape(10.dp), color = HoneyGold) {
                                Text("x$combo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF3E2800), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        if (shieldActive) {
                            Icon(Icons.Rounded.Shield, contentDescription = "Perisai", tint = BambooGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color(0xCC0F172A), shadowElevation = 3.dp) {
                        IconButton(
                            onClick = { GameSoundEffects.toggleMute() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("racing_sound_button")
                        ) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara",
                                tint = Color.White
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xCC0F172A), shadowElevation = 3.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(3) { idx ->
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = if (idx < lives) LavaRed else Color(0xFF475569), modifier = Modifier.size(18.dp))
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

            statusPopup?.let { popup ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HoneyGold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = popup,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3E2800),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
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
                onClick = { steer(-1) },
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
                        turboTimer = 4.2f
                        statusPopup = "TURBO OVERDRIVE!"
                        statusPopupTimer = 1.4f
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
                onClick = { steer(1) },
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
            subtitle = "Kamu meraih skor $score di sirkuit Neon Balap Kart Blox!",
            starsEarned = if (wonFull && score >= 180) 5 else if (wonFull) 4 else 3,
            unlockedSticker = if (wonFull) PandaSticker.TURBO_RACER else null,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetRace() },
            onBackHome = onBack
        )
    }
}

private fun DrawScope.drawPerspBlock(center: Offset, w: Float, h: Float, color: Color) {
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
        1 -> Color(0xFF06B6D4)
        else -> Color(0xFFF472B6)
    }
    val c2 = when (kind) {
        0 -> Color(0xFF4ADE80)
        1 -> Color(0xFF67E8F9)
        else -> Color(0xFFFBCFE8)
    }
    drawPerspBlock(Offset(base.x + sway * 0.6f, base.y - size * 0.95f), size * 0.95f, size * 0.65f, c1)
    drawPerspBlock(Offset(base.x + sway, base.y - size * 1.48f), size * 0.65f, size * 0.45f, c2)
}
