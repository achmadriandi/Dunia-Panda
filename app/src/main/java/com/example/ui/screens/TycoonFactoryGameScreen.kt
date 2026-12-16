package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Factory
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
import com.example.ui.components.Particle3D
import com.example.ui.components.TreeKind3D
import com.example.ui.components.VirtualAnalogJoystick
import com.example.ui.components.drawButterfly3D
import com.example.ui.components.drawFloatingStar3D
import com.example.ui.components.drawFlowerPatch3D
import com.example.ui.components.drawParticles3D
import com.example.ui.components.drawPrism3D
import com.example.ui.components.drawRobloxCharacter3D
import com.example.ui.components.drawTree3D
import com.example.ui.components.spawnBurst3D
import com.example.ui.components.step3D
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow
import kotlin.math.hypot
import kotlin.math.sin

private data class TycoonPad3D(
    val id: String,
    val title: String,
    val cost: Int,
    val incomeBonus: Int,
    val wx: Float,
    val wy: Float,
    val color: Color
)

private data class BobaCube3D(var progress: Float, val color: Color, val upgraded: Boolean = false)

@Composable
fun TycoonFactoryGameScreen(
    equippedAccessory: PandaAccessory,
    outfitColor: OutfitColor = OutfitColor.OCEAN,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    val pads = remember {
        listOf(
            TycoonPad3D("dropper_berry", "Dropper Stroberi", 25, 10, -2.8f, -1.6f, Color(0xFFF43F5E)),
            TycoonPad3D("dropper_matcha", "Dropper Matcha", 75, 18, -2.8f, 1.4f, Color(0xFF10B981)),
            TycoonPad3D("laser_x2", "Gerbang Laser x2", 140, 26, 0.0f, -2.2f, Color(0xFF06B6D4)),
            TycoonPad3D("robot_barista", "Robot Barista", 260, 40, 2.2f, -2.2f, Color(0xFF8B5CF6)),
            TycoonPad3D("golden_tank", "Tangki Boba Emas", 420, 60, 2.6f, 1.8f, HoneyGold),
            TycoonPad3D("royal_statue", "Patung Raja Boba", 680, 100, 0.0f, 2.8f, StarYellow)
        )
    }

    var cash by remember { mutableIntStateOf(35) }
    var vaultBuffer by remember { mutableFloatStateOf(0f) }
    var vaultStored by remember { mutableIntStateOf(20) }
    val owned = remember { mutableStateListOf<String>() }
    val cubes = remember { mutableStateListOf<BobaCube3D>() }
    val particles = remember { mutableStateListOf<Particle3D>() }

    var overclockTimer by remember { mutableFloatStateOf(0f) }
    var overclockCooldown by remember { mutableFloatStateOf(0f) }

    var pX by remember { mutableFloatStateOf(0f) }
    var pY by remember { mutableFloatStateOf(1.2f) }
    var pZ by remember { mutableFloatStateOf(0f) }
    var velZ by remember { mutableFloatStateOf(0f) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var spawnAccum by remember { mutableFloatStateOf(0f) }
    var jumpRequest by remember { mutableStateOf(false) }

    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    val baseIncomePerSec = 5 + pads.filter { owned.contains(it.id) }.sumOf { it.incomeBonus }
    val incomePerSec = if (overclockTimer > 0f) baseIncomePerSec * 2 else baseIncomePerSec
    val hasLaser = owned.contains("laser_x2")

    fun triggerOverclock() {
        if (overclockCooldown > 0f || isCompleted) return
        overclockTimer = 6.0f
        overclockCooldown = 10.0f
        particles.spawnBurst3D(pX, pY, pZ + 0.8f, StarYellow, 18, speed = 3.8f)
        GameSoundEffects.playUpgrade()
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun tryPurchase(pad: TycoonPad3D) {
        if (owned.contains(pad.id) || cash < pad.cost) return
        cash -= pad.cost
        owned.add(pad.id)
        particles.spawnBurst3D(pad.wx, pad.wy, 0.9f, pad.color, 20, speed = 4.2f)
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (pad.id == "royal_statue" && !rewardSent) {
            GameSoundEffects.playVictory()
            rewardSent = true
            isCompleted = true
            onGameCompleted(GameZone.TYCOON, "Raja Pabrik Boba 3D", 5L, PandaSticker.TYCOON_BOSS)
        } else {
            GameSoundEffects.playUpgrade()
        }
    }

    fun resetFactory() {
        cash = 35
        vaultStored = 20
        vaultBuffer = 0f
        overclockTimer = 0f
        overclockCooldown = 0f
        owned.clear()
        cubes.clear()
        particles.clear()
        pX = 0f; pY = 1.2f; pZ = 0f
        isCompleted = false
        rewardSent = false
    }

    LaunchedEffect(isCompleted) {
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
                if (overclockTimer > 0f) overclockTimer = (overclockTimer - dt).coerceAtLeast(0f)
                if (overclockCooldown > 0f) overclockCooldown = (overclockCooldown - dt).coerceAtLeast(0f)
                particles.step3D(dt)

                // Walk 3D character
                val vx = (joyX + joyY) * 3.2f
                val vy = (-joyX + joyY) * 3.2f
                if (hypot(vx, vy) > 0.15f) {
                    walkPhase += dt * 11f
                    pX = (pX + vx * dt).coerceIn(-4.2f, 4.2f)
                    pY = (pY + vy * dt).coerceIn(-4.2f, 4.2f)
                }
                if (jumpRequest && pZ <= 0.01f) {
                    velZ = 6.0f
                    jumpRequest = false
                    particles.spawnBurst3D(pX, pY, 0.1f, Color.White, 6, speed = 1.8f)
                    GameSoundEffects.playJump()
                } else {
                    jumpRequest = false
                }
                velZ -= 16f * dt
                pZ = (pZ + velZ * dt).coerceAtLeast(0f)
                if (pZ == 0f) velZ = 0f

                // Passive vault production + direct income
                vaultBuffer += incomePerSec * dt
                if (vaultBuffer >= 1f) {
                    val g = vaultBuffer.toInt()
                    vaultStored += g
                    cash += (g / 2).coerceAtLeast(1)
                    vaultBuffer -= g
                }

                // Step on Cash Vault Pad (at x=3.2, y=0.0)
                if (hypot(pX - 3.2f, pY - 0.0f) < 1.15f && vaultStored > 0) {
                    cash += vaultStored
                    vaultStored = 0
                    particles.spawnBurst3D(3.2f, 0.0f, 0.7f, StarYellow, 16, speed = 3.5f)
                    GameSoundEffects.playCoin()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                // Step on any Buy Pad to auto-buy when affordable!
                pads.forEach { pad ->
                    if (!owned.contains(pad.id) && cash >= pad.cost && hypot(pX - pad.wx, pY - pad.wy) < 1.0f) {
                        tryPurchase(pad)
                    }
                }

                // 3D Conveyor Cubes
                val speedMult = if (overclockTimer > 0f) 1.9f else 1.0f
                spawnAccum += dt * speedMult
                val rate = (1.25f - owned.size * 0.14f).coerceAtLeast(0.32f)
                if (spawnAccum >= rate) {
                    spawnAccum = 0f
                    val cols = listOf(Color(0xFFFB7185), Color(0xFF34D399), Color(0xFF60A5FA), Color(0xFFFBBF24))
                    cubes.add(BobaCube3D(0f, cols[cubes.size % cols.size]))
                }
                val iter = cubes.listIterator()
                while (iter.hasNext()) {
                    val c = iter.next()
                    val np = c.progress + dt * 0.35f * speedMult
                    if (np >= 1f) {
                        particles.spawnBurst3D(2.8f, 0.0f, 0.55f, c.color, 5, speed = 2.0f)
                        iter.remove()
                    } else iter.set(c.copy(progress = np, upgraded = c.upgraded || (hasLaser && np >= 0.5f)))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFEDD5), Color(0xFFFDE68A), Color(0xFFFEF3C7))))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(size.width, size.height) * 0.095f
            val cam = Camera3D(pX, pY, pZ * 0.3f, size.width * 0.5f, size.height * 0.52f, scale)

            // 11x11 Factory Floor with lush green grass garden border
            for (gx in -5..5) {
                for (gy in -5..5) {
                    val isBorder = gx == -5 || gx == 5 || gy == -5 || gy == 5
                    val col = when {
                        isBorder && (gx + gy) % 2 == 0 -> Color(0xFF4ADE80)
                        isBorder -> Color(0xFF22C55E)
                        (gx + gy) % 2 == 0 -> Color(0xFFE2E8F0)
                        else -> Color(0xFFCBD5E1)
                    }
                    drawPrism3D(cam, gx - 0.5f, gy - 0.5f, -0.4f, 0.98f, 0.98f, 0.4f, col, hasStuds = isBorder)
                }
            }

            // Central 3D Conveyor Belt (-3..3 along X at Y=0)
            drawPrism3D(cam, -3.2f, -0.5f, 0f, 6.2f, 1.0f, 0.25f, Color(0xFF334155))

            val drawables = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            // Perimeter swaying trees, flowers, and butterflies
            listOf(
                Triple(-5.0f, -5.0f, TreeKind3D.OAK),
                Triple(5.0f, -5.0f, TreeKind3D.SAKURA),
                Triple(-5.0f, 5.0f, TreeKind3D.PINE),
                Triple(5.0f, 5.0f, TreeKind3D.BAMBOO),
                Triple(-5.0f, 0.0f, TreeKind3D.SAKURA),
                Triple(0.0f, -5.0f, TreeKind3D.OAK),
                Triple(5.0f, 0.0f, TreeKind3D.PINE),
                Triple(0.0f, 5.0f, TreeKind3D.BAMBOO)
            ).forEach { (tx, ty, kind) ->
                drawables.add((tx + ty) to { drawTree3D(cam, tx, ty, 0f, animTime, kind, 0.95f) })
            }
            listOf(
                Triple(-4.9f, -2.5f, Color(0xFFF43F5E)),
                Triple(4.9f, -2.5f, Color(0xFFFACC15)),
                Triple(-2.5f, 4.9f, Color(0xFFA855F7)),
                Triple(2.5f, -4.9f, Color(0xFF38BDF8))
            ).forEach { (fx, fy, fcol) ->
                drawables.add((fx + fy) to { drawFlowerPatch3D(cam, fx, fy, 0f, animTime, fcol) })
            }
            drawables.add(10f to {
                drawButterfly3D(cam, -3.2f, -3.2f, 1.6f, 1.5f, 1.3f, animTime, Color(0xFFF472B6))
                drawButterfly3D(cam, 3.2f, 3.2f, 1.8f, 1.4f, -1.1f, animTime, Color(0xFF38BDF8))
            })

            // Cash Collector Vault Pad on East end (3.2, 0.0)
            drawables.add(3.2f to {
                drawPrism3D(cam, 2.7f, -0.6f, 0f, 1.2f, 1.2f, 0.16f, BambooGreen, glowAlpha = 0.28f)
                drawFloatingStar3D(cam, 3.3f, 0f, 0.7f, 0.16f, animTime, StarYellow, 0.28f)
            })

            // Moving 3D Boba Cubes on conveyor
            cubes.forEach { cube ->
                val cx = -2.8f + cube.progress * 5.4f
                val sizeB = if (cube.upgraded) 0.38f else 0.28f
                drawables.add((cx + 0.1f) to {
                    drawPrism3D(cam, cx - sizeB / 2f, -sizeB / 2f, 0.25f, sizeB, sizeB, sizeB, cube.color, glowAlpha = if (cube.upgraded) 0.25f else 0f)
                })
            }

            // 3D Upgrade Pads & Spawned 3D Machines!
            pads.forEach { pad ->
                val isOwned = owned.contains(pad.id)
                drawables.add((pad.wx + pad.wy) to {
                    if (isOwned) {
                        val h = if (pad.id == "royal_statue") 1.8f else 1.1f
                        drawPrism3D(cam, pad.wx - 0.5f, pad.wy - 0.5f, 0f, 1.0f, 1.0f, h, pad.color, hasStuds = true, glowAlpha = 0.18f)
                    } else {
                        val canBuy = cash >= pad.cost
                        val pulse = 0.25f + 0.15f * sin(animTime * 6f)
                        drawPrism3D(
                            cam,
                            pad.wx - 0.55f,
                            pad.wy - 0.55f,
                            0f,
                            1.1f,
                            1.1f,
                            0.14f,
                            if (canBuy) BambooGreen else Color(0xFF94A3B8),
                            glowAlpha = if (canBuy) pulse else 0f
                        )
                        if (canBuy) {
                            val ringCenter = cam.project(pad.wx, pad.wy, 0.18f)
                            drawCircle(StarYellow.copy(alpha = 0.85f), scale * (0.45f + 0.10f * sin(animTime * 6f)), ringCenter, style = Stroke(width = 3.5f))
                        }
                    }
                })
            }

            // 3D Player Character
            val isMoving = hypot(joyX, joyY) > 0.1f
            drawables.add((pX + pY + 0.05f) to {
                drawRobloxCharacter3D(cam, pX, pY, pZ, 0f, walkPhase, isMoving, outfitColor, equippedAccessory, animTime)
            })

            drawables.sortedBy { it.first }.forEach { (_, fn) -> fn() }
            drawParticles3D(cam, particles)
        }

        // Top HUD + Raja Boba Progress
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
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("tycoon_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }

                Surface(shape = RoundedCornerShape(20.dp), color = if (overclockTimer > 0f) Color(0xFFEA580C) else BambooGreen, shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = Color.White)
                        Text("$$cash (+$incomePerSec/dtk)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp) {
                        IconButton(onClick = { GameSoundEffects.toggleMute() }, modifier = Modifier.minimumInteractiveComponentSize().testTag("tycoon_sound_button")) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara"
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 3.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Factory, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(18.dp))
                            Text("${owned.size}/${pads.size}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xD90F172A), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (overclockTimer > 0f) "⚡ OVERCLOCK 2X (${overclockTimer.toInt() + 1}s)" else "Target: Raja Boba",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (overclockTimer > 0f) StarYellow else Color.White
                    )
                    LinearProgressIndicator(
                        progress = { (owned.size.toFloat() / pads.size.toFloat()).coerceIn(0f, 1f) },
                        color = StarYellow,
                        trackColor = Color(0xFF334155),
                        modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Quick-Buy Upgrade Strip + Joystick
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pads.filter { !owned.contains(it.id) }, key = { it.id }) { pad ->
                    val canBuy = cash >= pad.cost
                    Button(
                        onClick = { tryPurchase(pad) },
                        enabled = canBuy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pad.id == "royal_statue") GrapePurple else BambooGreen
                        ),
                        modifier = Modifier.testTag("tycoon_upgrade_${pad.id}")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${pad.title} • $${pad.cost}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualAnalogJoystick(onMove = { x, y -> joyX = x; joyY = y })

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    Surface(
                        shape = CircleShape,
                        color = if (overclockCooldown <= 0f) ElectricCyan else if (overclockTimer > 0f) Color(0xFFEA580C) else Color(0xFF64748B),
                        shadowElevation = 6.dp,
                        onClick = { triggerOverclock() },
                        modifier = Modifier.size(60.dp).clip(CircleShape).testTag("tycoon_overclock_btn")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = "Overclock 2x", tint = Color.White, modifier = Modifier.size(22.dp))
                            Text(if (overclockCooldown > 0f) "${overclockCooldown.toInt()}s" else "2X!", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = HoneyGold,
                        shadowElevation = 8.dp,
                        onClick = { jumpRequest = true },
                        modifier = Modifier.size(72.dp).clip(CircleShape)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(28.dp))
                            Text("LOMPAT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Raja Pabrik Boba 3D!",
            subtitle = "Pulau pabrikmu kini berdiri megah dengan Patung Raja Boba Emas!",
            starsEarned = 5,
            unlockedSticker = PandaSticker.TYCOON_BOSS,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetFactory() },
            onBackHome = onBack
        )
    }
}
