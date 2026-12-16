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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.components.TreeKind3D
import com.example.ui.components.VirtualAnalogJoystick
import com.example.ui.components.drawButterfly3D
import com.example.ui.components.drawFloatingStar3D
import com.example.ui.components.drawFlowerPatch3D
import com.example.ui.components.drawPrism3D
import com.example.ui.components.drawRobloxCharacter3D
import com.example.ui.components.drawTree3D
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.hypot
import kotlin.random.Random

private data class TowerBlock3D(val x: Float, val y: Float, val z: Float, val w: Float, val d: Float, val h: Float, val color: Color)
private data class Meteor3D(val wx: Float, val wy: Float, var wz: Float)

@Composable
fun DisasterSurvivalGameScreen(
    equippedAccessory: PandaAccessory,
    outfitColor: OutfitColor = OutfitColor.OCEAN,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    // 3D Multi-tier Rescue Tower on a 9x9 Island
    val towerBlocks = remember {
        listOf(
            // Step 1, Step 2, High Safe Roof
            TowerBlock3D(-2.6f, -2.6f, 0f, 1.8f, 1.8f, 0.7f, Color(0xFFF59E0B)),
            TowerBlock3D(-1.0f, -2.6f, 0f, 1.8f, 1.8f, 1.4f, Color(0xFFD97706)),
            TowerBlock3D(0.6f, -2.6f, 0f, 2.2f, 2.2f, 2.1f, Color(0xFFB45309))
        )
    }

    var sessionId by remember { mutableIntStateOf(0) }
    var wave by remember { mutableIntStateOf(1) } // 1: Meteor, 2: Banjir Naik, 3: Angin Topan
    var waveTimer by remember { mutableFloatStateOf(10f) }
    var lives by remember { mutableIntStateOf(3) }
    var invuln by remember { mutableFloatStateOf(0f) }

    var pX by remember { mutableFloatStateOf(0f) }
    var pY by remember { mutableFloatStateOf(1.8f) }
    var pZ by remember { mutableFloatStateOf(0f) }
    var velZ by remember { mutableFloatStateOf(0f) }
    var grounded by remember { mutableStateOf(true) }
    var groundBelowZ by remember { mutableFloatStateOf(0f) }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var jumpQueued by remember { mutableStateOf(false) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }

    val meteors = remember { mutableStateListOf<Meteor3D>() }
    var floodHeight by remember { mutableFloatStateOf(-0.2f) }
    var spawnAccum by remember { mutableFloatStateOf(0f) }
    var bonusStars by remember { mutableIntStateOf(0) }
    var starPos by remember { mutableStateOf(Offset(1.6f, -1.5f)) }

    var isFinished by remember { mutableStateOf(false) }
    var didWinAll by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun resetArena() {
        wave = 1; waveTimer = 10f; lives = 3; invuln = 0f
        pX = 0f; pY = 1.8f; pZ = 0f; velZ = 0f
        meteors.clear(); floodHeight = -0.2f; bonusStars = 0
        isFinished = false; didWinAll = false; rewardSent = false
        sessionId++
    }

    fun takeHit() {
        if (invuln > 0f || isFinished) return
        lives -= 1
        invuln = 1.4f
        GameSoundEffects.playHit()
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (lives <= 0) {
            isFinished = true
            didWinAll = false
            if (!rewardSent) {
                rewardSent = true
                onGameCompleted(GameZone.DISASTER, "Bertahan 3D Gelombang $wave", (wave + 1).toLong().coerceIn(2L, 4L), null)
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
                animTime += dt
                if (invuln > 0f) invuln = (invuln - dt).coerceAtLeast(0f)

                waveTimer -= dt
                if (waveTimer <= 0f) {
                    if (wave < 3) {
                        wave += 1
                        waveTimer = 11f
                        meteors.clear()
                        GameSoundEffects.playCheckpoint()
                    } else {
                        isFinished = true
                        didWinAll = true
                        GameSoundEffects.playVictory()
                        if (!rewardSent) {
                            rewardSent = true
                            val stars = (5 + if (bonusStars >= 2) 1 else 0).toLong()
                            onGameCompleted(GameZone.DISASTER, "Selamat Bencana Pulau 3D!", stars, PandaSticker.DISASTER_HERO)
                        }
                        return@withFrameNanos
                    }
                }

                // Movement + cyclone wind in Wave 3
                val wind = if (wave == 3) 0.75f else 0f
                val vx = (joyX + joyY) * 3.4f + wind
                val vy = (-joyX + joyY) * 3.4f
                if (hypot(vx, vy) > 0.15f) {
                    walkPhase += dt * 11f
                    pX = (pX + vx * dt).coerceIn(-4.8f, 4.8f)
                    pY = (pY + vy * dt).coerceIn(-4.8f, 4.8f)
                }

                if (jumpQueued && grounded) {
                    velZ = 6.9f
                    grounded = false
                    jumpQueued = false
                    GameSoundEffects.playJump()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                // Height collision against 3D tower steps + island floor (0f)
                var supportTop = 0f
                for (b in towerBlocks) {
                    if (pX >= b.x - 0.25f && pX <= b.x + b.w + 0.25f && pY >= b.y - 0.25f && pY <= b.y + b.d + 0.25f) {
                        val top = b.z + b.h
                        if (pZ >= top - 0.45f && top > supportTop) supportTop = top
                    }
                }
                groundBelowZ = supportTop
                velZ -= 16.5f * dt
                pZ += velZ * dt
                if (pZ <= supportTop) {
                    pZ = supportTop
                    velZ = 0f
                    grounded = true
                } else {
                    grounded = false
                }

                // Wave hazards
                if (wave == 1 || wave == 3) {
                    spawnAccum += dt
                    val interval = if (wave == 1) 0.65f else 0.55f
                    if (spawnAccum >= interval) {
                        spawnAccum = 0f
                        meteors.add(Meteor3D(Random.nextFloat() * 7.2f - 3.6f, Random.nextFloat() * 7.2f - 3.6f, 6.2f))
                    }
                }
                val mIter = meteors.listIterator()
                while (mIter.hasNext()) {
                    val m = mIter.next()
                    m.wz -= 4.2f * dt
                    if (m.wz <= 0.2f) {
                        if (hypot(pX - m.wx, pY - m.wy) < 1.05f && pZ < 1.2f) {
                            takeHit()
                        }
                        mIter.remove()
                    }
                }

                floodHeight = if (wave == 2) {
                    val p = (10f - waveTimer) / 10f
                    -0.1f + p * 1.55f
                } else {
                    (floodHeight - 1.5f * dt).coerceAtLeast(-0.2f)
                }
                if (wave == 2 && pZ + 0.35f < floodHeight) {
                    takeHit()
                }

                if (hypot(pX - starPos.x, pY - starPos.y) < 0.85f) {
                    bonusStars += 1
                    starPos = Offset(Random.nextFloat() * 7.6f - 3.8f, Random.nextFloat() * 7.6f - 3.8f)
                    GameSoundEffects.playCoin()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    val waveTitle = when (wave) {
        1 -> "Gelombang 1: Hujan Meteor 3D!"
        2 -> "Gelombang 2: Banjir Naik! Panjat Menara!"
        else -> "Gelombang 3: Badai Topan & Meteor!"
    }
    val skyColors = when (wave) {
        1 -> listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFFDE68A))
        2 -> listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFFBAE6FD))
        else -> listOf(Color(0xFF334155), Color(0xFF475569), Color(0xFFCBD5E1))
    }

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(skyColors))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(size.width, size.height) * 0.095f
            val cam = Camera3D(pX * 0.65f, pY * 0.65f, pZ * 0.4f, size.width * 0.5f, size.height * 0.56f, scale)

            // 11x11 Island base
            for (gx in -5..5) {
                for (gy in -5..5) {
                    val col = if ((gx + gy) % 2 == 0) Color(0xFF22C55E) else Color(0xFF4ADE80)
                    drawPrism3D(cam, gx - 0.5f, gy - 0.5f, -0.45f, 0.98f, 0.98f, 0.45f, col, hasStuds = true)
                }
            }

            // Meteor Ground Target Shadows
            meteors.forEach { m ->
                val target = cam.project(m.wx, m.wy, 0.04f)
                drawCircle(LavaRed.copy(alpha = 0.40f), scale * 0.62f, target)
                drawCircle(LavaRed, scale * 0.62f, target, style = Stroke(width = 3f))
            }

            val drawables = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()
            val windAnim = if (wave == 3) animTime * 2.4f else animTime
            listOf(
                Triple(-4.8f, -4.8f, TreeKind3D.PINE),
                Triple(4.8f, -4.8f, TreeKind3D.OAK),
                Triple(-4.8f, 4.8f, TreeKind3D.SAKURA),
                Triple(4.8f, 4.8f, TreeKind3D.BAMBOO),
                Triple(4.8f, 0.2f, TreeKind3D.OAK),
                Triple(-4.8f, 0.8f, TreeKind3D.PINE)
            ).forEach { (tx, ty, kind) ->
                drawables.add((tx + ty) to { drawTree3D(cam, tx, ty, 0f, windAnim, kind, 0.95f) })
            }
            listOf(
                Triple(-3.4f, 3.8f, Color(0xFFFACC15)),
                Triple(3.6f, 3.6f, Color(0xFFF43F5E)),
                Triple(3.8f, -2.8f, Color(0xFFA855F7)),
                Triple(-3.6f, -0.6f, Color(0xFF38BDF8))
            ).forEach { (fx, fy, fcol) ->
                drawables.add((fx + fy) to { drawFlowerPatch3D(cam, fx, fy, 0f, windAnim, fcol) })
            }
            drawables.add(11f to {
                drawButterfly3D(cam, 2.2f, 2.5f, 1.6f, 1.5f, if (wave == 3) 2.5f else 1.2f, animTime, Color(0xFFFACC15))
                drawButterfly3D(cam, -2.4f, 3.1f, 1.9f, 1.3f, if (wave == 3) -2.4f else -1.1f, animTime, Color(0xFF38BDF8))
            })

            towerBlocks.forEach { b ->
                drawables.add((b.x + b.w * 0.5f + b.y + b.d * 0.5f) to {
                    drawPrism3D(cam, b.x, b.y, b.z, b.w, b.d, b.h, b.color, hasStuds = true)
                })
            }

            drawables.add((starPos.x + starPos.y) to {
                drawFloatingStar3D(cam, starPos.x, starPos.y, 0.55f, 0f, animTime)
            })

            meteors.forEach { m ->
                drawables.add((m.wx + m.wy + m.wz * 0.1f) to {
                    drawPrism3D(cam, m.wx - 0.35f, m.wy - 0.35f, m.wz, 0.7f, 0.7f, 0.7f, LavaRed, glowAlpha = 0.35f)
                })
            }

            if (invuln <= 0f || ((invuln * 10).toInt() % 2 == 0)) {
                val isMoving = hypot(joyX, joyY) > 0.1f
                drawables.add((pX + pY + pZ * 0.1f + 0.05f) to {
                    drawRobloxCharacter3D(cam, pX, pY, pZ, groundBelowZ, walkPhase, isMoving, outfitColor, equippedAccessory, animTime)
                })
            }

            drawables.sortedBy { it.first }.forEach { (_, fn) -> fn() }

            // Translucent 3D Flood Water overlay during Wave 2
            if (floodHeight > 0.02f) {
                drawPrism3D(
                    cam = cam,
                    x = -5.5f,
                    y = -5.5f,
                    z = 0.01f,
                    w = 11.0f,
                    d = 11.0f,
                    h = floodHeight,
                    topColor = Color(0x8806B6D4),
                    leftColor = Color(0x880284C7),
                    rightColor = Color(0x880369A1)
                )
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("disaster_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { idx ->
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = if (idx < lives) LavaRed else Color(0xFFCBD5E1), modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 3.dp) {
                        IconButton(onClick = { GameSoundEffects.toggleMute() }, modifier = Modifier.minimumInteractiveComponentSize().testTag("disaster_sound_button")) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara"
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFF0F172A), shadowElevation = 3.dp) {
                        Text("${waveTimer.toInt() + 1} dtk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StarYellow, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = LavaRed.copy(alpha = 0.92f), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(waveTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualAnalogJoystick(onMove = { x, y -> joyX = x; joyY = y })

            Surface(
                shape = CircleShape,
                color = BambooGreen,
                shadowElevation = 8.dp,
                onClick = { jumpQueued = true },
                modifier = Modifier.size(76.dp).clip(CircleShape).testTag("disaster_jump_btn")
            ) {
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(30.dp))
                    Text("LOMPAT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (isFinished) {
        CelebrationOverlay(
            title = if (didWinAll) "Pahlawan Pulau 3D!" else "Usaha Hebat!",
            subtitle = if (didWinAll) "Kamu lolos dari Hujan Meteor 3D, Banjir Menara, dan Badai Topan!" else "Kamu bertahan hingga Gelombang $wave!",
            starsEarned = if (didWinAll) (5 + if (bonusStars >= 2) 1 else 0) else (wave + 1).coerceIn(2, 4),
            unlockedSticker = if (didWinAll) PandaSticker.DISASTER_HERO else null,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetArena() },
            onBackHome = onBack
        )
    }
}
