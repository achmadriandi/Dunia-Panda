package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Pets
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.ui.components.Camera3D
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.Particle3D
import com.example.ui.components.TreeKind3D
import com.example.ui.components.VirtualAnalogJoystick
import com.example.ui.components.drawButterfly3D
import com.example.ui.components.drawFlowerPatch3D
import com.example.ui.components.drawParticles3D
import com.example.ui.components.drawPrism3D
import com.example.ui.components.drawRobloxCharacter3D
import com.example.ui.components.drawTree3D
import com.example.ui.components.spawnBurst3D
import com.example.ui.components.step3D
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class SimPet(
    val name: String,
    val rarity: String,
    val power: Int,
    val color: Color
)

private data class BreakableNode3D(
    val id: Int,
    val title: String,
    val wx: Float,
    val wy: Float,
    val size: Float,
    val maxHp: Int,
    val hp: Int,
    val rewardGems: Int,
    val color: Color,
    val isBoss: Boolean = false
)

@Composable
fun PetSimulatorGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit,
    outfitColor: OutfitColor = OutfitColor.OCEAN
) {
    val haptics = LocalHapticFeedback.current

    val meadowPets = remember {
        listOf(
            SimPet("Ayam Emas", "Umum", 8, StarYellow),
            SimPet("Kelinci Pink", "Langka", 14, Color(0xFFF472B6)),
            SimPet("Rubah Api", "Epik", 22, Color(0xFFF97316))
        )
    }
    val crystalPets = remember {
        listOf(
            SimPet("Naga Biru", "Epik", 32, Color(0xFF38BDF8)),
            SimPet("Kucing Galaksi", "Legendaris", 48, GrapePurple),
            SimPet("Panda Kristal", "Mitos", 70, ElectricCyan)
        )
    }

    var gems by remember { mutableIntStateOf(20) }
    val ownedPets = remember {
        mutableStateListOf(SimPet("Anak Panda Mini", "Pemula", 6, Color(0xFF22C55E)))
    }
    var statusText by remember { mutableStateOf("Dekati peti/kristal 3D lalu tekan SERANG!") }
    var animTime by remember { mutableFloatStateOf(0f) }

    // 3D Player position on a 10x10 Crystal Meadow island (-4.5..4.5)
    var px by remember { mutableFloatStateOf(0f) }
    var py by remember { mutableFloatStateOf(2.8f) }
    var pz by remember { mutableFloatStateOf(0f) }
    var vz by remember { mutableFloatStateOf(0f) }
    var grounded by remember { mutableStateOf(true) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var jumpQueued by remember { mutableStateOf(false) }

    // Visual hit pulse, particles, Auto-Attack & Hyper Fever 2x
    var attackPulse by remember { mutableFloatStateOf(0f) }
    var autoAttack by remember { mutableStateOf(false) }
    var autoAccum by remember { mutableFloatStateOf(0f) }
    var feverCharge by remember { mutableFloatStateOf(0f) }
    var feverTimer by remember { mutableFloatStateOf(0f) }
    val particles = remember { mutableStateListOf<Particle3D>() }

    val nodes = remember {
        mutableStateListOf(
            BreakableNode3D(1, "Koin Emas", -2.8f, 1.4f, 0.72f, 24, 24, 18, StarYellow),
            BreakableNode3D(2, "Peti Harta", 2.8f, 1.4f, 0.85f, 50, 50, 38, HoneyGold),
            BreakableNode3D(3, "Kristal Biru", -2.6f, -2.2f, 0.92f, 95, 95, 72, ElectricCyan),
            BreakableNode3D(4, "Permata Raja Pelangi", 0f, -2.8f, 1.32f, 220, 220, 180, GrapePurple, isBoss = true)
        )
    }

    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    val basePower = ownedPets.sortedByDescending { it.power }.take(4).sumOf { it.power }
    val teamPower = if (feverTimer > 0f) basePower * 2 else basePower

    // Nearest target within attack range (or closest overall)
    val nearestPair = nodes.mapIndexed { idx, node -> idx to hypot(node.wx - px, node.wy - py) }
        .minByOrNull { it.second }
    val nearestIdx = nearestPair?.first ?: 0
    val nearestDist = nearestPair?.second ?: 99f
    val targetNode = nodes.getOrNull(nearestIdx)

    fun resetPetsGame() {
        gems = 20
        px = 0f; py = 2.8f; pz = 0f; vz = 0f; grounded = true
        autoAttack = false; feverCharge = 0f; feverTimer = 0f
        particles.clear()
        ownedPets.clear()
        ownedPets.add(SimPet("Anak Panda Mini", "Pemula", 6, Color(0xFF22C55E)))
        nodes.clear()
        nodes.addAll(
            listOf(
                BreakableNode3D(1, "Koin Emas", -2.8f, 1.4f, 0.72f, 24, 24, 18, StarYellow),
                BreakableNode3D(2, "Peti Harta", 2.8f, 1.4f, 0.85f, 50, 50, 38, HoneyGold),
                BreakableNode3D(3, "Kristal Biru", -2.6f, -2.2f, 0.92f, 95, 95, 72, ElectricCyan),
                BreakableNode3D(4, "Permata Raja Pelangi", 0f, -2.8f, 1.32f, 220, 220, 180, GrapePurple, isBoss = true)
            )
        )
        statusText = "Dekati peti/kristal 3D lalu tekan SERANG atau aktifkan AUTO!"
        isCompleted = false
        rewardSent = false
    }

    fun hitNode(index: Int, silent: Boolean = false) {
        if (index !in nodes.indices || isCompleted) return
        val node = nodes[index]
        attackPulse = 0.25f
        val mult = if (feverTimer > 0f) 2 else 1
        val dmg = basePower * mult
        val nextHp = node.hp - dmg
        particles.spawnBurst3D(node.wx, node.wy, 0.7f, node.color, 7, speed = 2.6f)
        if (feverTimer <= 0f) {
            feverCharge = (feverCharge + 0.14f).coerceAtMost(1f)
            if (feverCharge >= 1f) {
                feverTimer = 6.0f
                feverCharge = 0f
                particles.spawnBurst3D(px, py, pz + 0.8f, StarYellow, 20, speed = 4.2f)
                GameSoundEffects.playUpgrade()
                statusText = "🔥 HYPER FEVER 2X AKTIF! Serangan & Permata berlipat ganda!"
            }
        }
        if (!silent && hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (nextHp <= 0) {
            val earned = node.rewardGems * mult
            gems += earned
            particles.spawnBurst3D(node.wx, node.wy, 0.9f, StarYellow, 18, speed = 4.0f)
            statusText = "+$earned 💎 dari ${node.title}!"
            if (node.isBoss && !rewardSent) {
                GameSoundEffects.playVictory()
                rewardSent = true
                isCompleted = true
                onGameCompleted(
                    GameZone.PETS,
                    "Hancurkan Permata Raja 3D (${ownedPets.size} Pet)",
                    5L,
                    PandaSticker.PET_MASTER
                )
            } else {
                GameSoundEffects.playCoin()
                nodes[index] = node.copy(
                    maxHp = (node.maxHp * 1.25f).toInt(),
                    hp = (node.maxHp * 1.25f).toInt(),
                    rewardGems = (node.rewardGems * 1.25f).toInt()
                )
            }
        } else {
            if (!silent) GameSoundEffects.playTap()
            nodes[index] = node.copy(hp = nextHp)
        }
    }

    fun hatchEgg(cost: Int, pool: List<SimPet>) {
        if (gems < cost) return
        gems -= cost
        val pet = pool[Random.nextInt(pool.size)]
        ownedPets.add(pet)
        particles.spawnBurst3D(px, py, pz + 0.7f, pet.color, 18, speed = 3.8f)
        statusText = "Menetas: ${pet.name} (${pet.rarity}, ATK +${pet.power})!"
        GameSoundEffects.playUpgrade()
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(isCompleted) {
        var lastNanos = 0L
        while (!isCompleted) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNanos = nanos
                animTime += dt
                if (attackPulse > 0f) attackPulse = (attackPulse - dt).coerceAtLeast(0f)
                if (feverTimer > 0f) feverTimer = (feverTimer - dt).coerceAtLeast(0f)
                particles.step3D(dt)

                if (autoAttack) {
                    autoAccum += dt
                    if (autoAccum >= 0.58f) {
                        autoAccum = 0f
                        val nIdx = nodes.mapIndexed { idx, node -> idx to hypot(node.wx - px, node.wy - py) }
                            .minByOrNull { it.second }?.first ?: 0
                        hitNode(nIdx, silent = true)
                    }
                }

                val vx = (joyX + joyY) * 3.8f
                val vy = (-joyX + joyY) * 3.8f
                px = (px + vx * dt).coerceIn(-5.2f, 4.8f)
                py = (py + vy * dt).coerceIn(-5.2f, 4.8f)
                if (hypot(joyX, joyY) > 0.1f) walkPhase += dt * 11f

                if (jumpQueued && grounded) {
                    vz = 8.0f
                    grounded = false
                    jumpQueued = false
                    particles.spawnBurst3D(px, py, 0.1f, Color.White, 8, speed = 2.0f)
                    GameSoundEffects.playJump()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                if (!grounded) {
                    vz -= 22f * dt
                    pz += vz * dt
                    if (pz <= 0f) {
                        pz = 0f
                        vz = 0f
                        grounded = true
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF67E8F9), Color(0xFFD9F99D))))
    ) {
        // Full 3D Crystal Meadow World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = (size.minDimension / 8.8f).coerceIn(36f, 68f)
            val cam = Camera3D(
                camX = px * 0.72f,
                camY = py * 0.72f,
                camZ = pz * 0.4f,
                centerX = size.width * 0.5f,
                centerY = size.height * 0.47f,
                scale = scale
            )

            // 1. 12x12 3D Meadow Floor Tiles
            for (gx in -6..5) {
                for (gy in -6..5) {
                    val isBossZone = gx in -1..0 && gy in -4..-2
                    val isPath = abs(gx) <= 0 || abs(gy) <= 0
                    val topCol = when {
                        isBossZone -> Color(0xFFE9D5FF)
                        isPath -> Color(0xFFFEF08A)
                        (gx + gy) % 2 == 0 -> Color(0xFF4ADE80)
                        else -> Color(0xFF22C55E)
                    }
                    drawPrism3D(cam, gx.toFloat(), gy.toFloat(), -0.55f, 1f, 1f, 0.55f, topCol, hasStuds = true)
                }
            }

            // 2. Depth-sorted 3D Props, Chests, Crystals, Pets & Poko Avatar
            val renderItems = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            // Lush varied 3D Trees with wind sway + blooming flower patches + butterflies
            listOf(
                Triple(-5.2f, -5.2f, TreeKind3D.SAKURA),
                Triple(4.8f, -5.2f, TreeKind3D.PINE),
                Triple(-5.2f, 4.8f, TreeKind3D.OAK),
                Triple(4.8f, 4.8f, TreeKind3D.BAMBOO),
                Triple(-5.2f, -0.4f, TreeKind3D.PINE),
                Triple(4.8f, -0.4f, TreeKind3D.SAKURA),
                Triple(-0.4f, 4.8f, TreeKind3D.BAMBOO),
                Triple(-3.4f, -4.8f, TreeKind3D.OAK)
            ).forEach { (tx, ty, kind) ->
                renderItems.add((tx + ty) to { drawTree3D(cam, tx, ty, 0f, animTime, kind, 1.0f) })
            }
            listOf(
                Triple(-1.8f, 3.6f, Color(0xFFF43F5E)),
                Triple(1.8f, 3.6f, Color(0xFFFACC15)),
                Triple(-3.8f, -0.8f, Color(0xFFA855F7)),
                Triple(3.8f, -0.8f, Color(0xFF38BDF8)),
                Triple(-2.0f, -3.6f, Color(0xFFF472B6)),
                Triple(2.0f, -3.6f, Color(0xFFFACC15))
            ).forEach { (fx, fy, fcol) ->
                renderItems.add((fx + fy) to { drawFlowerPatch3D(cam, fx, fy, 0f, animTime, fcol) })
            }
            renderItems.add(12f to {
                drawButterfly3D(cam, -2.5f, 1.5f, 1.6f, 1.6f, 1.4f, animTime, Color(0xFFF472B6))
                drawButterfly3D(cam, 2.5f, -1.5f, 1.8f, 1.8f, -1.2f, animTime, Color(0xFF38BDF8))
                drawButterfly3D(cam, 0f, 0f, 2.1f, 2.4f, 1.0f, animTime, Color(0xFFFACC15))
            })

            // Breakable 3D Chests / Crystals
            nodes.forEachIndexed { idx, node ->
                val isSelected = idx == nearestIdx
                val shake = if (isSelected && attackPulse > 0f) sin(animTime * 45f) * 0.08f else 0f
                val bob = if (node.isBoss) sin(animTime * 2.5f) * 0.14f else 0f
                val h = if (node.isBoss) 1.55f else node.size * 0.92f
                renderItems.add((node.wx + node.wy) to {
                    // Selection ring on ground
                    if (isSelected && nearestDist < 2.6f) {
                        val c = cam.project(node.wx, node.wy, 0.03f)
                        drawOval(
                            color = Color(0x55FFFFFF),
                            topLeft = Offset(c.x - scale * node.size * 0.9f, c.y - scale * node.size * 0.45f),
                            size = Size(scale * node.size * 1.8f, scale * node.size * 0.9f)
                        )
                    }
                    drawPrism3D(
                        cam = cam,
                        x = node.wx - node.size * 0.5f + shake,
                        y = node.wy - node.size * 0.5f,
                        z = bob,
                        w = node.size,
                        d = node.size,
                        h = h,
                        topColor = node.color,
                        hasStuds = !node.isBoss,
                        glowAlpha = if (node.isBoss) 0.28f else if (isSelected) 0.16f else 0f
                    )
                    if (node.isBoss) {
                        // Crown crystal spire on boss
                        drawPrism3D(
                            cam = cam,
                            x = node.wx - 0.34f + shake,
                            y = node.wy - 0.34f,
                            z = h + bob,
                            w = 0.68f,
                            d = 0.68f,
                            h = 0.55f,
                            topColor = StarYellow,
                            glowAlpha = 0.25f
                        )
                    }
                })
            }

            // Equipped 3D Blocky Pets orbiting Poko in 3D!
            val activePets = ownedPets.sortedByDescending { it.power }.take(4)
            activePets.forEachIndexed { idx, pet ->
                val angle = animTime * 2.2f + idx * (2f * Math.PI.toFloat() / activePets.size)
                val petX = px + cos(angle) * 1.15f
                val petY = py + sin(angle) * 1.15f
                val petZ = pz + 0.14f + abs(sin(animTime * 4.5f + idx)) * 0.16f
                renderItems.add((petX + petY) to {
                    // Pet ground shadow
                    val sh = cam.project(petX, petY, 0.02f)
                    drawOval(Color(0x33000000), Offset(sh.x - scale * 0.18f, sh.y - scale * 0.09f), Size(scale * 0.36f, scale * 0.18f))
                    // 3D Blocky Pet Cube
                    drawPrism3D(cam, petX - 0.22f, petY - 0.22f, petZ, 0.44f, 0.44f, 0.40f, pet.color, hasStuds = true)
                    // Ears
                    drawPrism3D(cam, petX - 0.20f, petY - 0.10f, petZ + 0.40f, 0.12f, 0.12f, 0.12f, pet.color)
                    drawPrism3D(cam, petX + 0.08f, petY - 0.10f, petZ + 0.40f, 0.12f, 0.12f, 0.12f, pet.color)
                    // Eyes
                    val e1 = cam.project(petX - 0.08f, petY + 0.23f, petZ + 0.24f)
                    val e2 = cam.project(petX + 0.08f, petY + 0.23f, petZ + 0.24f)
                    drawCircle(Color(0xFF0F172A), scale * 0.055f, e1)
                    drawCircle(Color(0xFF0F172A), scale * 0.055f, e2)
                })
            }

            // 3D Poko Avatar
            renderItems.add((px + py) to {
                drawRobloxCharacter3D(
                    cam = cam,
                    wx = px,
                    wy = py,
                    wz = pz,
                    groundZ = 0f,
                    walkPhase = walkPhase,
                    isMoving = hypot(joyX, joyY) > 0.1f,
                    outfitColor = outfitColor,
                    accessory = equippedAccessory,
                    animTime = animTime
                )
            })

            renderItems.sortedBy { it.first }.forEach { (_, drawFn) -> drawFn() }

            // Glowing Energy Beams from orbiting pets to Target Crystal on attack!
            if (attackPulse > 0f && targetNode != null) {
                val targetCenter = cam.project(targetNode.wx, targetNode.wy, 0.6f)
                activePets.forEachIndexed { idx, pet ->
                    val angle = animTime * 2.2f + idx * (2f * Math.PI.toFloat() / activePets.size)
                    val petX = px + cos(angle) * 1.15f
                    val petY = py + sin(angle) * 1.15f
                    val petZ = pz + 0.35f + abs(sin(animTime * 4.5f + idx)) * 0.16f
                    val fromPt = cam.project(petX, petY, petZ)
                    val beamColor = if (feverTimer > 0f) StarYellow else pet.color
                    drawLine(beamColor.copy(alpha = 0.78f), fromPt, targetCenter, strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.9f), fromPt, targetCenter, strokeWidth = 2.5f, cap = StrokeCap.Round)
                }
            }
            drawParticles3D(cam, particles)
        }

        // Top HUD + Target Crystal Health Bar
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
                Surface(shape = CircleShape, color = Color.White, shadowElevation = 4.dp) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pets_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }

                Surface(shape = RoundedCornerShape(20.dp), color = BloxBlue, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = Color(0xFF67E8F9), modifier = Modifier.size(20.dp))
                        Text("$gems Permata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 4.dp) {
                        IconButton(
                            onClick = { GameSoundEffects.toggleMute() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pets_sound_button")
                        ) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara"
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 4.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Pets, contentDescription = null, tint = GrapePurple, modifier = Modifier.size(18.dp))
                            Text("ATK $teamPower", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Target Crystal HP Strip + Status Banner
            if (targetNode != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xECFFFFFF),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Target Terdekat: ${targetNode.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "HP ${targetNode.hp}/${targetNode.maxHp} (+${targetNode.rewardGems} 💎)",
                                style = MaterialTheme.typography.labelMedium,
                                color = BloxBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (targetNode.hp.toFloat() / targetNode.maxHp.toFloat()).coerceIn(0f, 1f) },
                            color = targetNode.color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF475569)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (feverTimer > 0f) "🔥 FEVER 2X (${feverTimer.toInt() + 1}s)" else "⚡ Fever 2x",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (feverTimer > 0f) Color(0xFFD97706) else GrapePurple
                            )
                            LinearProgressIndicator(
                                progress = { if (feverTimer > 0f) (feverTimer / 6f).coerceIn(0f, 1f) else feverCharge },
                                color = if (feverTimer > 0f) StarYellow else GrapePurple,
                                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls: Hatchery + Owned Pets + 360° Joystick + Auto / Attack / Jump
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Owned Pets + Quick Hatch Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    Button(
                        onClick = { hatchEgg(40, meadowPets) },
                        enabled = gems >= 40,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hatch_meadow_egg")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Telur Rumput 40💎", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                item {
                    Button(
                        onClick = { hatchEgg(120, crystalPets) },
                        enabled = gems >= 120,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GrapePurple),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hatch_crystal_egg")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Telur Kristal 120💎", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                items(ownedPets) { pet ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xEEFFFFFF),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "${pet.name} (${pet.power})",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualAnalogJoystick(
                    onMove = { x, y -> joyX = x; joyY = y }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (autoAttack) StarYellow else Color(0xCC0F172A),
                        shadowElevation = 6.dp,
                        onClick = {
                            autoAttack = !autoAttack
                            GameSoundEffects.playTap()
                        },
                        modifier = Modifier.height(60.dp).testTag("pets_auto_btn")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = "Auto Serang", tint = if (autoAttack) Color(0xFF0F172A) else Color.White, modifier = Modifier.size(20.dp))
                            Text("AUTO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = if (autoAttack) Color(0xFF0F172A) else Color.White)
                        }
                    }

                    Button(
                        onClick = { hitNode(nearestIdx) },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (feverTimer > 0f) Color(0xFFEA580C) else if (nearestDist < 2.6f) Color(0xFFF59E0B) else BloxBlue
                        ),
                        modifier = Modifier
                            .height(64.dp)
                            .testTag("pet_node_${targetNode?.id ?: 1}")
                    ) {
                        Icon(Icons.Rounded.Pets, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(5.dp))
                        Text("SERANG!", fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }

                    Surface(
                        shape = CircleShape,
                        color = BambooGreen,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures(onPress = { jumpQueued = true })
                            }
                            .testTag("pets_jump_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Kolektor Pet Kristal 3D!",
            subtitle = "Tim pet 3D-mu menghancurkan Permata Raja dengan total ${ownedPets.size} teman hewan!",
            starsEarned = 5,
            unlockedSticker = PandaSticker.PET_MASTER,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetPetsGame() },
            onBackHome = onBack
        )
    }
}
