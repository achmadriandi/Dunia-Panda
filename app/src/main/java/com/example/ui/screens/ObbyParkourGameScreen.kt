package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.Camera3D
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.Particle3D
import com.example.ui.components.TreeKind3D
import com.example.ui.components.VirtualAnalogJoystick
import com.example.ui.components.drawButterfly3D
import com.example.ui.components.drawFloatingStar3D
import com.example.ui.components.drawParticles3D
import com.example.ui.components.drawPrism3D
import com.example.ui.components.drawRobloxCharacter3D
import com.example.ui.components.drawTree3D
import com.example.ui.components.spawnBurst3D
import com.example.ui.components.step3D
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.hypot
import kotlin.math.sin

private enum class Obby3DKind { SOLID, CHECKPOINT, MOVING_Y, BOUNCE, LAVA, FINISH }

private data class ObbyBlock3D(
    val baseX: Float,
    val baseY: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val h: Float,
    val color: Color,
    val kind: Obby3DKind = Obby3DKind.SOLID,
    val moveAmp: Float = 0f,
    val moveSpeed: Float = 1.6f
)

private data class Star3DPos(val x: Float, val y: Float, val z: Float)

@Composable
fun ObbyParkourGameScreen(
    equippedAccessory: PandaAccessory,
    outfitColor: OutfitColor = OutfitColor.OCEAN,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    val course = remember {
        listOf(
            // Stage 1: Pulau Taman & Tangga Pelangi 3D
            ObbyBlock3D(-1.4f, -1.4f, -0.5f, 3.0f, 3.0f, 0.5f, Color(0xFF22C55E), Obby3DKind.SOLID),
            ObbyBlock3D(2.0f, -0.8f, 0.0f, 1.9f, 1.9f, 0.5f, Color(0xFF3B82F6), Obby3DKind.SOLID),
            ObbyBlock3D(4.4f, -0.8f, 0.5f, 1.9f, 1.9f, 0.5f, Color(0xFFA855F7), Obby3DKind.SOLID),
            ObbyBlock3D(6.8f, -1.4f, 0.9f, 2.8f, 2.8f, 0.5f, Color(0xFF10B981), Obby3DKind.CHECKPOINT),

            // Stage 2: Jembatan Lava & Trampolin 3D
            ObbyBlock3D(10.0f, -0.9f, 0.9f, 1.9f, 1.9f, 0.5f, Color(0xFFF59E0B), Obby3DKind.SOLID),
            ObbyBlock3D(12.1f, -0.9f, 0.85f, 1.4f, 1.9f, 0.45f, LavaRed, Obby3DKind.LAVA),
            ObbyBlock3D(13.7f, -0.9f, 0.9f, 2.0f, 2.0f, 0.5f, Color(0xFF06B6D4), Obby3DKind.BOUNCE),
            ObbyBlock3D(13.6f, -4.4f, 2.4f, 2.8f, 2.8f, 0.5f, Color(0xFFEC4899), Obby3DKind.CHECKPOINT),

            // Stage 3: Platform Melayang Bergerak
            ObbyBlock3D(10.2f, -3.8f, 2.4f, 1.9f, 1.9f, 0.5f, Color(0xFF8B5CF6), Obby3DKind.MOVING_Y, moveAmp = 1.5f, moveSpeed = 1.6f),
            ObbyBlock3D(7.3f, -3.8f, 2.8f, 1.9f, 1.9f, 0.5f, Color(0xFF0EA5E9), Obby3DKind.MOVING_Y, moveAmp = -1.5f, moveSpeed = 1.9f),
            ObbyBlock3D(3.8f, -4.4f, 3.1f, 2.8f, 2.8f, 0.5f, Color(0xFF10B981), Obby3DKind.CHECKPOINT),

            // Stage 4: Taman Awan Sakura & Trampolin Tinggi
            ObbyBlock3D(0.9f, -4.0f, 3.1f, 2.0f, 2.0f, 0.5f, Color(0xFFF97316), Obby3DKind.BOUNCE),
            ObbyBlock3D(-2.6f, -4.5f, 4.5f, 3.0f, 3.0f, 0.5f, Color(0xFF22C55E), Obby3DKind.CHECKPOINT),

            // Stage 5: Lintasan Zigzag & Lava Atas
            ObbyBlock3D(-5.8f, -4.0f, 4.8f, 1.9f, 1.9f, 0.5f, Color(0xFFA855F7), Obby3DKind.MOVING_Y, moveAmp = 1.4f, moveSpeed = 1.8f),
            ObbyBlock3D(-8.6f, -3.6f, 5.1f, 2.0f, 2.0f, 0.5f, Color(0xFF06B6D4), Obby3DKind.SOLID),
            ObbyBlock3D(-10.8f, -3.6f, 5.05f, 1.4f, 2.0f, 0.45f, LavaRed, Obby3DKind.LAVA),
            ObbyBlock3D(-12.6f, -4.0f, 5.2f, 2.8f, 2.8f, 0.5f, Color(0xFF10B981), Obby3DKind.CHECKPOINT),

            // Stage 6: Trampolin Terakhir -> Kastil Mahkota Puncak
            ObbyBlock3D(-12.4f, -0.6f, 5.3f, 2.1f, 2.1f, 0.5f, Color(0xFF06B6D4), Obby3DKind.BOUNCE),
            ObbyBlock3D(-12.6f, 2.8f, 6.9f, 3.2f, 3.2f, 0.65f, StarYellow, Obby3DKind.FINISH)
        )
    }

    val coins = remember {
        listOf(
            Star3DPos(2.9f, 0.1f, 1.1f),
            Star3DPos(5.3f, 0.1f, 1.6f),
            Star3DPos(10.9f, 0.0f, 2.0f),
            Star3DPos(14.7f, -2.9f, 3.6f),
            Star3DPos(11.1f, -2.9f, 3.5f),
            Star3DPos(8.2f, -2.9f, 3.9f),
            Star3DPos(1.9f, -3.0f, 4.9f),
            Star3DPos(-1.1f, -3.0f, 5.8f),
            Star3DPos(-4.8f, -3.0f, 6.0f),
            Star3DPos(-7.6f, -2.6f, 6.2f),
            Star3DPos(-11.4f, 1.0f, 7.6f)
        )
    }

    var sessionId by remember { mutableIntStateOf(0) }
    var pX by remember { mutableFloatStateOf(0f) }
    var pY by remember { mutableFloatStateOf(0f) }
    var pZ by remember { mutableFloatStateOf(0.05f) }
    var velZ by remember { mutableFloatStateOf(0f) }
    var grounded by remember { mutableStateOf(true) }
    var groundBelowZ by remember { mutableFloatStateOf(0f) }

    var cpX by remember { mutableFloatStateOf(0f) }
    var cpY by remember { mutableFloatStateOf(0f) }
    var cpZ by remember { mutableFloatStateOf(0.1f) }
    var stageNum by remember { mutableIntStateOf(1) }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var jumpQueued by remember { mutableStateOf(false) }
    var jumpsLeft by remember { mutableIntStateOf(2) }
    var dashTimer by remember { mutableFloatStateOf(0f) }
    var dashCooldown by remember { mutableFloatStateOf(0f) }
    var shakeTimer by remember { mutableFloatStateOf(0f) }
    var lastDirX by remember { mutableFloatStateOf(1f) }
    var lastDirY by remember { mutableFloatStateOf(0f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }

    val particles = remember { mutableStateListOf<Particle3D>() }
    val collectedCoins = remember { mutableStateListOf<Int>() }
    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetObby() {
        pX = 0f; pY = 0f; pZ = 0.05f; velZ = 0f
        cpX = 0f; cpY = 0f; cpZ = 0.1f
        stageNum = 1
        jumpsLeft = 2
        dashTimer = 0f
        dashCooldown = 0f
        shakeTimer = 0f
        particles.clear()
        collectedCoins.clear()
        isCompleted = false
        rewardSent = false
        sessionId++
    }

    LaunchedEffect(sessionId, isCompleted) {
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
                animTime += dt
                particles.step3D(dt)
                if (dashCooldown > 0f) dashCooldown = (dashCooldown - dt).coerceAtLeast(0f)
                if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)

                val vx = (joyX + joyY) * 3.5f
                val vy = (-joyX + joyY) * 3.5f
                val mag = hypot(vx, vy)
                if (mag > 0.15f) {
                    lastDirX = vx / mag
                    lastDirY = vy / mag
                    walkPhase += dt * 12f
                    pX += vx * dt
                    pY += vy * dt
                }
                if (dashTimer > 0f) {
                    dashTimer = (dashTimer - dt).coerceAtLeast(0f)
                    pX += lastDirX * 7.2f * dt
                    pY += lastDirY * 7.2f * dt
                    particles.spawnBurst3D(pX, pY, pZ + 0.4f, listOf(ElectricCyan, Color.White), count = 2, speed = 1.4f)
                }

                if (jumpQueued) {
                    if (grounded) {
                        velZ = 7.0f
                        grounded = false
                        jumpsLeft = 1
                        GameSoundEffects.playJump()
                        particles.spawnBurst3D(pX, pY, pZ + 0.1f, listOf(Color.White, Color(0xFFBAE6FD)), count = 6, speed = 2.0f)
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (jumpsLeft > 0) {
                        velZ = 6.5f
                        jumpsLeft = 0
                        GameSoundEffects.playBounce()
                        particles.spawnBurst3D(pX, pY, pZ + 0.1f, listOf(ElectricCyan, StarYellow, Color.White), count = 10, speed = 3.0f)
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    jumpQueued = false
                }

                val prevZ = pZ
                velZ = (velZ - 16.5f * dt).coerceAtLeast(-12f)
                pZ += velZ * dt

                var bestSupport: ObbyBlock3D? = null
                var bestTop = -999f
                var curTopUnder = -10f

                for ((idx, b) in course.withIndex()) {
                    val curY = b.baseY + if (b.kind == Obby3DKind.MOVING_Y) sin(animTime * b.moveSpeed) * b.moveAmp else 0f
                    val topZ = b.z + b.h
                    val insideX = pX >= b.baseX - 0.25f && pX <= b.baseX + b.w + 0.25f
                    val insideY = pY >= curY - 0.25f && pY <= curY + b.d + 0.25f
                    if (insideX && insideY) {
                        if (topZ <= pZ + 0.25f && topZ > curTopUnder) curTopUnder = topZ
                        if (velZ <= 0f && prevZ >= topZ - 0.35f && pZ <= topZ + 0.05f && topZ > bestTop) {
                            bestTop = topZ
                            bestSupport = b
                            if (b.kind == Obby3DKind.CHECKPOINT) {
                                cpX = b.baseX + b.w * 0.5f
                                cpY = curY + b.d * 0.5f
                                cpZ = topZ + 0.15f
                                val nextStage = when {
                                    idx >= 16 -> 6
                                    idx >= 12 -> 5
                                    idx >= 10 -> 4
                                    idx >= 7 -> 3
                                    else -> 2
                                }
                                if (nextStage > stageNum) {
                                    stageNum = nextStage
                                    GameSoundEffects.playCheckpoint()
                                }
                            }
                        }
                    }
                }

                groundBelowZ = curTopUnder
                val landed = bestSupport
                if (landed != null) {
                    pZ = bestTop
                    when (landed.kind) {
                        Obby3DKind.LAVA -> {
                            particles.spawnBurst3D(pX, pY, pZ + 0.4f, listOf(LavaRed, Color(0xFFF97316), StarYellow), count = 14, speed = 4.2f)
                            shakeTimer = 0.28f
                            pX = cpX; pY = cpY; pZ = cpZ; velZ = 0f
                            jumpsLeft = 2
                            GameSoundEffects.playHit()
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        Obby3DKind.BOUNCE -> {
                            velZ = 9.5f
                            grounded = false
                            jumpsLeft = 1
                            particles.spawnBurst3D(pX, pY, pZ + 0.2f, listOf(ElectricCyan, Color.White), count = 10, speed = 3.5f)
                            GameSoundEffects.playBounce()
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        Obby3DKind.FINISH -> {
                            velZ = 0f
                            grounded = true
                            jumpsLeft = 2
                            isCompleted = true
                            particles.spawnBurst3D(pX, pY, pZ + 0.5f, listOf(StarYellow, BambooGreen, Color(0xFFEC4899)), count = 20, speed = 4.8f)
                            GameSoundEffects.playVictory()
                            if (!rewardSent) {
                                rewardSent = true
                                val stars = if (collectedCoins.size >= 6) 6L else 5L
                                onGameCompleted(
                                    GameZone.OBBY,
                                    "Menang Obby 3D (${collectedCoins.size} bintang)",
                                    stars,
                                    PandaSticker.OBBY_CHAMP
                                )
                            }
                        }
                        else -> {
                            velZ = 0f
                            grounded = true
                            jumpsLeft = 2
                        }
                    }
                } else {
                    grounded = false
                }

                // Collect 3D stars
                coins.forEachIndexed { idx, c ->
                    if (!collectedCoins.contains(idx) && hypot(pX - c.x, pY - c.y) < 0.85f && kotlin.math.abs(pZ - c.z) < 1.3f) {
                        collectedCoins.add(idx)
                        particles.spawnBurst3D(c.x, c.y, c.z, listOf(StarYellow, Color.White), count = 10, speed = 3.2f)
                        GameSoundEffects.playCoin()
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                // Fell off sky tower -> respawn at last checkpoint
                if (pZ < -3.5f) {
                    shakeTimer = 0.25f
                    pX = cpX; pY = cpY; pZ = cpZ; velZ = 0f
                    jumpsLeft = 2
                    GameSoundEffects.playHit()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFBAE6FD))))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(size.width, size.height) * 0.105f
            val shakeX = if (shakeTimer > 0f) sin(animTime * 60f) * 10f else 0f
            val cam = Camera3D(
                camX = pX,
                camY = pY,
                camZ = pZ * 0.72f,
                centerX = size.width * 0.5f + shakeX,
                centerY = size.height * 0.54f,
                scale = scale
            )

            // Decorative sky clouds underneath
            for (i in 0..7) {
                val cx = size.width * ((i * 0.19f + animTime * 0.02f) % 1.2f - 0.1f)
                val cy = size.height * (0.20f + (i % 3) * 0.25f)
                drawOval(Color.White.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Size(160f, 55f))
            }

            val drawables = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            course.forEach { b ->
                val curY = b.baseY + if (b.kind == Obby3DKind.MOVING_Y) sin(animTime * b.moveSpeed) * b.moveAmp else 0f
                val depth = (b.baseX + b.w * 0.5f) + (curY + b.d * 0.5f) + b.z * 0.1f
                drawables.add(depth to {
                    drawPrism3D(
                        cam = cam,
                        x = b.baseX,
                        y = curY,
                        z = b.z,
                        w = b.w,
                        d = b.d,
                        h = b.h,
                        topColor = b.color,
                        hasStuds = b.kind != Obby3DKind.LAVA,
                        glowAlpha = if (b.kind == Obby3DKind.BOUNCE || b.kind == Obby3DKind.FINISH || b.kind == Obby3DKind.LAVA) 0.24f else 0f
                    )
                    if (b.kind == Obby3DKind.CHECKPOINT) {
                        val fx = b.baseX + b.w * 0.8f
                        val fy = curY + b.d * 0.2f
                        drawPrism3D(cam, fx, fy, b.z + b.h, 0.10f, 0.10f, 1.1f, Color(0xFF1E293B))
                        drawPrism3D(cam, fx, fy, b.z + b.h + 0.65f, 0.55f, 0.12f, 0.40f, BambooGreen)
                        drawTree3D(cam, b.baseX + 0.45f, curY + 0.45f, b.z + b.h, animTime, TreeKind3D.SAKURA, 0.58f)
                    } else if (b.kind == Obby3DKind.FINISH) {
                        drawTree3D(cam, b.baseX + 0.5f, curY + 0.5f, b.z + b.h, animTime, TreeKind3D.SAKURA, 0.72f)
                        drawTree3D(cam, b.baseX + b.w - 0.5f, curY + 0.5f, b.z + b.h, animTime, TreeKind3D.PINE, 0.72f)
                        drawFloatingStar3D(cam, b.baseX + b.w * 0.5f, curY + b.d * 0.5f, b.z + b.h + 1.0f, b.z + b.h, animTime, Color(0xFFFF9F1C), 0.45f)
                    }
                })
            }

            drawables.add((-1.2f + 1.2f) to {
                drawTree3D(cam, -1.0f, 1.1f, 0f, animTime, TreeKind3D.OAK, 0.72f)
                drawButterfly3D(cam, pX, pY, pZ + 2.2f, 2.4f, 1.3f, animTime, Color(0xFFF472B6))
                drawButterfly3D(cam, pX + 1.5f, pY - 1.5f, pZ + 2.6f, 2.8f, -1.0f, animTime, Color(0xFF38BDF8))
            })

            coins.forEachIndexed { idx, c ->
                if (!collectedCoins.contains(idx)) {
                    drawables.add((c.x + c.y + c.z * 0.1f) to {
                        drawFloatingStar3D(cam, c.x, c.y, c.z, c.z - 0.5f, animTime)
                    })
                }
            }

            val isMoving = hypot(joyX, joyY) > 0.1f
            drawables.add((pX + pY + pZ * 0.1f + 0.05f) to {
                drawRobloxCharacter3D(
                    cam = cam,
                    wx = pX,
                    wy = pY,
                    wz = pZ,
                    groundZ = if (groundBelowZ > -5f) groundBelowZ else pZ - 1.5f,
                    walkPhase = walkPhase,
                    isMoving = isMoving,
                    outfitColor = outfitColor,
                    accessory = equippedAccessory,
                    animTime = animTime
                )
            })

            drawables.sortedBy { it.first }.forEach { (_, fn) -> fn() }
            drawParticles3D(cam, particles)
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
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("obby_back_button")) {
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
                        Text("Tahap $stageNum/6", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(18.dp))
                        Text("${collectedCoins.size}/${coins.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    IconButton(onClick = { GameSoundEffects.toggleMute() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "Suara"
                        )
                    }
                }
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    IconButton(onClick = { resetObby() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Replay, contentDescription = "Ulangi Obby")
                    }
                }
            }
        }

        // Bottom 360 Joystick + Dash + Double-Jump
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualAnalogJoystick(onMove = { x, y -> joyX = x; joyY = y }, modifier = Modifier.testTag("obby_joystick"))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                Surface(
                    shape = CircleShape,
                    color = if (dashCooldown <= 0f) ElectricCyan else Color(0xFF64748B),
                    shadowElevation = 6.dp,
                    onClick = {
                        if (dashCooldown <= 0f) {
                            dashTimer = 0.22f
                            dashCooldown = 1.6f
                            GameSoundEffects.playBounce()
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    modifier = Modifier.size(60.dp).clip(CircleShape).testTag("obby_dash_btn")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Dash", tint = Color.White, modifier = Modifier.size(22.dp))
                        Text("DASH", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = BambooGreen,
                    shadowElevation = 8.dp,
                    onClick = { jumpQueued = true },
                    modifier = Modifier.size(76.dp).clip(CircleShape).testTag("obby_jump_btn")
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
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Juara Menara Obby 3D!",
            subtitle = "Kamu berhasil menaklukkan lintasan 3D dan mengumpulkan ${collectedCoins.size} bintang!",
            starsEarned = if (collectedCoins.size >= 4) 6 else 5,
            unlockedSticker = PandaSticker.OBBY_CHAMP,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetObby() },
            onBackHome = onBack
        )
    }
}
