package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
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
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.abs
import kotlin.math.hypot

private enum class SandboxBlock3D(val label: String, val color: Color) {
    EMPTY("Hapus", Color.Transparent),
    GRASS("Rumput", Color(0xFF22C55E)),
    BRICK("Pelangi", Color(0xFF8B5CF6)),
    BOUNCE("Trampolin", ElectricCyan),
    LAVA("Lava", LavaRed),
    COIN("Koin 3D", StarYellow),
    GOAL("Finis", Color(0xFFF59E0B))
}

private data class VoxelColumn(
    val height: Int = 0, // 0..4 blocks tall
    val kind: SandboxBlock3D = SandboxBlock3D.EMPTY
)

private const val GRID_N = 7

@Composable
fun BlockBuilderGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit,
    outfitColor: OutfitColor = OutfitColor.OCEAN
) {
    val haptics = LocalHapticFeedback.current

    fun createPreset3D(template: Int): List<VoxelColumn> {
        val cells = MutableList(GRID_N * GRID_N) { VoxelColumn() }
        fun put(gx: Int, gy: Int, h: Int, k: SandboxBlock3D) {
            if (gx in 0 until GRID_N && gy in 0 until GRID_N) {
                cells[gy * GRID_N + gx] = VoxelColumn(h, k)
            }
        }
        when (template) {
            0 -> {
                // Menara Obby 3D
                put(0, 6, 1, SandboxBlock3D.GRASS)
                put(1, 6, 1, SandboxBlock3D.GRASS)
                put(2, 6, 1, SandboxBlock3D.LAVA)
                put(2, 5, 1, SandboxBlock3D.BRICK)
                put(3, 5, 2, SandboxBlock3D.BRICK)
                put(3, 4, 2, SandboxBlock3D.BOUNCE)
                put(4, 3, 3, SandboxBlock3D.GRASS)
                put(5, 3, 3, SandboxBlock3D.COIN)
                put(5, 2, 3, SandboxBlock3D.BRICK)
                put(6, 1, 4, SandboxBlock3D.GOAL)
            }
            1 -> {
                // Jembatan Lava 3D
                for (x in 1..5) {
                    put(x, 4, 1, SandboxBlock3D.LAVA)
                    put(x, 3, 1, SandboxBlock3D.LAVA)
                }
                put(0, 3, 1, SandboxBlock3D.GRASS)
                put(2, 3, 2, SandboxBlock3D.BRICK)
                put(3, 3, 2, SandboxBlock3D.COIN)
                put(4, 3, 2, SandboxBlock3D.BOUNCE)
                put(6, 2, 3, SandboxBlock3D.GOAL)
            }
            else -> {
                // Kanvas Kosong + Finis
                put(0, 6, 1, SandboxBlock3D.GRASS)
                put(6, 0, 1, SandboxBlock3D.GOAL)
            }
        }
        return cells
    }

    val columns = remember { mutableStateListOf<VoxelColumn>().apply { addAll(createPreset3D(0)) } }
    var selectedBrush by remember { mutableStateOf(SandboxBlock3D.BRICK) }
    var isPlayMode by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var animTime by remember { mutableFloatStateOf(0f) }

    // 3D Play Mode Physics (Grid world coordinates 0.0..7.0)
    var px by remember { mutableFloatStateOf(0.5f) }
    var py by remember { mutableFloatStateOf(6.5f) }
    var pz by remember { mutableFloatStateOf(1.0f) }
    var vz by remember { mutableFloatStateOf(0f) }
    var grounded by remember { mutableStateOf(true) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var jumpQueued by remember { mutableStateOf(false) }
    var boostTimer by remember { mutableFloatStateOf(0f) }
    val collectedCoins = remember { mutableStateListOf<Int>() }
    val particles = remember { mutableStateListOf<Particle3D>() }

    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun topZAt(wx: Float, wy: Float): Pair<Float, SandboxBlock3D?> {
        val gx = wx.toInt()
        val gy = wy.toInt()
        if (gx !in 0 until GRID_N || gy !in 0 until GRID_N) return 0f to null
        val col = columns[gy * GRID_N + gx]
        return when (col.kind) {
            SandboxBlock3D.EMPTY -> 0f to null
            SandboxBlock3D.COIN, SandboxBlock3D.GOAL -> (col.height - 1).coerceAtLeast(0).toFloat() to col.kind
            else -> col.height.toFloat() to col.kind
        }
    }

    fun enterPlayMode() {
        px = 0.5f
        py = 6.5f
        pz = topZAt(px, py).first + 0.1f
        vz = 0f
        grounded = true
        collectedCoins.clear()
        isPlayMode = true
    }

    LaunchedEffect(isPlayMode, isCompleted) {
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
                if (boostTimer > 0f) boostTimer = (boostTimer - dt).coerceAtLeast(0f)
                particles.step3D(dt)

                if (!isPlayMode) return@withFrameNanos

                val moveSpeed = if (boostTimer > 0f) 5.2f else 3.4f
                val vx = (joyX + joyY) * moveSpeed
                val vy = (-joyX + joyY) * moveSpeed
                px = (px + vx * dt).coerceIn(0.2f, GRID_N - 0.2f)
                py = (py + vy * dt).coerceIn(0.2f, GRID_N - 0.2f)
                if (hypot(joyX, joyY) > 0.1f) walkPhase += dt * 11f

                if (jumpQueued && grounded) {
                    vz = 8.4f
                    grounded = false
                    jumpQueued = false
                    particles.spawnBurst3D(px, py, pz + 0.1f, Color.White, 8, speed = 2.0f)
                    GameSoundEffects.playJump()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                val (surfaceZ, surfaceKind) = topZAt(px, py)
                vz -= 22f * dt
                val nextZ = pz + vz * dt

                if (nextZ <= surfaceZ && pz >= surfaceZ - 0.55f && vz <= 0f) {
                    pz = surfaceZ
                    vz = 0f
                    grounded = true
                    if (surfaceKind == SandboxBlock3D.BOUNCE) {
                        vz = 11.4f
                        boostTimer = 1.6f
                        grounded = false
                        particles.spawnBurst3D(px, py, pz + 0.2f, ElectricCyan, 14, speed = 3.4f)
                        GameSoundEffects.playBounce()
                    } else if (surfaceKind == SandboxBlock3D.LAVA) {
                        particles.spawnBurst3D(px, py, pz + 0.4f, LavaRed, 16, speed = 3.8f)
                        GameSoundEffects.playHit()
                        px = 0.5f; py = 6.5f; pz = topZAt(0.5f, 6.5f).first + 0.2f; vz = 0f
                    }
                } else {
                    pz = nextZ
                    grounded = false
                }

                // Coin / Goal check in current cell
                val gx = px.toInt().coerceIn(0, GRID_N - 1)
                val gy = py.toInt().coerceIn(0, GRID_N - 1)
                val idx = gy * GRID_N + gx
                val col = columns[idx]
                if (col.kind == SandboxBlock3D.COIN && !collectedCoins.contains(idx)) {
                    collectedCoins.add(idx)
                    particles.spawnBurst3D(gx + 0.5f, gy + 0.5f, pz + 0.8f, StarYellow, 14, speed = 3.2f)
                    GameSoundEffects.playCoin()
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (col.kind == SandboxBlock3D.GOAL && abs(pz - (col.height - 1).coerceAtLeast(0)) < 1.3f) {
                    isCompleted = true
                    GameSoundEffects.playVictory()
                    if (!rewardSent) {
                        rewardSent = true
                        onGameCompleted(
                            GameZone.SANDBOX,
                            "Menang di Dunia Voxel 3D Buatan Sendiri",
                            4L,
                            PandaSticker.WORLD_CREATOR
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFFF1F5F9))))
    ) {
        // 3D Voxel World Canvas (Build + Play)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(isPlayMode, selectedBrush) {
                    if (!isPlayMode) {
                        detectTapGestures { offset ->
                            val minDim = minOf(canvasSize.width, canvasSize.height).toFloat()
                            val scale = (minDim / 7.8f).coerceIn(34f, 66f)
                            val cam = Camera3D(
                                camX = 3.5f,
                                camY = 3.5f,
                                camZ = 0.6f,
                                centerX = canvasSize.width * 0.5f,
                                centerY = canvasSize.height * 0.50f,
                                scale = scale
                            )
                            // Pick nearest tapped 3D cell/column from front-to-back
                            var bestCell: Pair<Int, Float>? = null
                            for (gy in (GRID_N - 1) downTo 0) {
                                for (gx in (GRID_N - 1) downTo 0) {
                                    val idx = gy * GRID_N + gx
                                    val col = columns[idx]
                                    val h = if (col.kind == SandboxBlock3D.EMPTY) 0f else col.height.toFloat()
                                    val topCenter = cam.project(gx + 0.5f, gy + 0.5f, h)
                                    val dist = hypot(offset.x - topCenter.x, offset.y - topCenter.y)
                                    if (dist < scale * 0.68f) {
                                        if (bestCell == null || dist < bestCell.second) {
                                            bestCell = idx to dist
                                        }
                                    }
                                }
                            }
                            bestCell?.let { (idx, _) ->
                                val cur = columns[idx]
                                val updated = when (selectedBrush) {
                                    SandboxBlock3D.EMPTY -> {
                                        val nh = (cur.height - 1).coerceAtLeast(0)
                                        if (nh == 0) VoxelColumn() else cur.copy(height = nh)
                                    }
                                    SandboxBlock3D.COIN, SandboxBlock3D.GOAL -> {
                                        VoxelColumn(height = cur.height.coerceIn(1, 4), kind = selectedBrush)
                                    }
                                    else -> {
                                        val nextH = if (cur.kind == selectedBrush) ((cur.height % 4) + 1) else cur.height.coerceAtLeast(1)
                                        VoxelColumn(height = nextH, kind = selectedBrush)
                                    }
                                }
                                columns[idx] = updated
                                val gx = (idx % GRID_N) + 0.5f
                                val gy = (idx / GRID_N) + 0.5f
                                val pCol = if (selectedBrush == SandboxBlock3D.EMPTY) Color(0xFF94A3B8) else selectedBrush.color
                                particles.spawnBurst3D(gx, gy, updated.height.toFloat(), pCol, 10, speed = 2.5f)
                                GameSoundEffects.playTap()
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
        ) {
            val scale = (size.minDimension / 7.8f).coerceIn(34f, 66f)
            val cam = Camera3D(
                camX = if (isPlayMode) px * 0.5f + 1.75f else 3.5f,
                camY = if (isPlayMode) py * 0.5f + 1.75f else 3.5f,
                camZ = if (isPlayMode) pz * 0.35f + 0.6f else 0.6f,
                centerX = size.width * 0.5f,
                centerY = size.height * 0.50f,
                scale = scale
            )

            // 1. 7x7 Baseplate Floor with green lawn border
            for (gy in -1..GRID_N) {
                for (gx in -1..GRID_N) {
                    val isGrass = gx == -1 || gx == GRID_N || gy == -1 || gy == GRID_N
                    val col = when {
                        isGrass && (gx + gy) % 2 == 0 -> Color(0xFF4ADE80)
                        isGrass -> Color(0xFF22C55E)
                        (gx + gy) % 2 == 0 -> Color(0xFF94A3B8)
                        else -> Color(0xFFCBD5E1)
                    }
                    drawPrism3D(cam, gx.toFloat(), gy.toFloat(), -0.35f, 1f, 1f, 0.35f, col, hasStuds = !isPlayMode || isGrass)
                }
            }

            // 2. Depth-sorted Voxel Columns, Perimeter Trees/Butterflies & 3D Poko Avatar
            val renderItems = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()
            listOf(
                Triple(-0.6f, -0.6f, TreeKind3D.OAK),
                Triple(7.5f, -0.6f, TreeKind3D.SAKURA),
                Triple(-0.6f, 7.5f, TreeKind3D.PINE),
                Triple(7.5f, 7.5f, TreeKind3D.BAMBOO)
            ).forEach { (tx, ty, kind) ->
                renderItems.add((tx + ty) to { drawTree3D(cam, tx, ty, 0f, animTime, kind, 0.85f) })
            }
            listOf(
                Triple(3.5f, -0.5f, Color(0xFFF43F5E)),
                Triple(-0.5f, 3.5f, Color(0xFFFACC15)),
                Triple(7.5f, 3.5f, Color(0xFFA855F7))
            ).forEach { (fx, fy, fcol) ->
                renderItems.add((fx + fy) to { drawFlowerPatch3D(cam, fx, fy, 0f, animTime, fcol) })
            }
            renderItems.add(16f to {
                drawButterfly3D(cam, 1.2f, 1.2f, 2.5f, 1.8f, 1.2f, animTime, Color(0xFFF472B6))
                drawButterfly3D(cam, 5.8f, 5.5f, 2.8f, 1.6f, -1.0f, animTime, Color(0xFF38BDF8))
            })
            for (gy in 0 until GRID_N) {
                for (gx in 0 until GRID_N) {
                    val idx = gy * GRID_N + gx
                    val col = columns[idx]
                    if (col.kind == SandboxBlock3D.EMPTY || col.height <= 0) continue
                    val depth = gx + 0.5f + gy + 0.5f
                    renderItems.add(depth to {
                        when (col.kind) {
                            SandboxBlock3D.COIN -> {
                                val baseZ = (col.height - 1).coerceAtLeast(0).toFloat()
                                if (baseZ > 0f) {
                                    drawPrism3D(cam, gx.toFloat(), gy.toFloat(), 0f, 1f, 1f, baseZ, SandboxBlock3D.GRASS.color, hasStuds = true)
                                }
                                if (!isPlayMode || !collectedCoins.contains(idx)) {
                                    drawFloatingStar3D(cam, gx + 0.5f, gy + 0.5f, baseZ + 0.5f, baseZ, animTime)
                                }
                            }
                            SandboxBlock3D.GOAL -> {
                                val baseZ = (col.height - 1).coerceAtLeast(0).toFloat()
                                if (baseZ > 0f) {
                                    drawPrism3D(cam, gx.toFloat(), gy.toFloat(), 0f, 1f, 1f, baseZ, SandboxBlock3D.BRICK.color, hasStuds = true)
                                }
                                drawPrism3D(cam, gx + 0.1f, gy + 0.1f, baseZ, 0.8f, 0.8f, 0.25f, Color(0xFFF59E0B), glowAlpha = 0.28f)
                                drawPrism3D(cam, gx + 0.44f, gy + 0.44f, baseZ + 0.25f, 0.12f, 0.12f, 1.3f, Color(0xFF1E293B))
                                drawPrism3D(cam, gx + 0.44f, gy + 0.14f, baseZ + 1.1f, 0.45f, 0.30f, 0.35f, StarYellow)
                            }
                            else -> {
                                for (layer in 0 until col.height) {
                                    drawPrism3D(
                                        cam = cam,
                                        x = gx.toFloat(),
                                        y = gy.toFloat(),
                                        z = layer.toFloat(),
                                        w = 1f,
                                        d = 1f,
                                        h = 1f,
                                        topColor = col.kind.color,
                                        hasStuds = true,
                                        glowAlpha = if (col.kind == SandboxBlock3D.LAVA || col.kind == SandboxBlock3D.BOUNCE) 0.15f else 0f
                                    )
                                }
                            }
                        }
                    })
                }
            }

            if (isPlayMode) {
                val (groundZ, _) = topZAt(px, py)
                renderItems.add((px + py + 0.1f) to {
                    drawRobloxCharacter3D(
                        cam = cam,
                        wx = px,
                        wy = py,
                        wz = pz,
                        groundZ = groundZ,
                        walkPhase = walkPhase,
                        isMoving = hypot(joyX, joyY) > 0.1f,
                        outfitColor = outfitColor,
                        accessory = equippedAccessory,
                        animTime = animTime
                    )
                })
            }

            renderItems.sortedBy { it.first }.forEach { (_, drawFn) -> drawFn() }
            drawParticles3D(cam, particles)
        }

        // Top Header & Template Presets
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
                            .testTag("sandbox_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp) {
                        IconButton(
                            onClick = { GameSoundEffects.toggleMute() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sandbox_sound_button")
                        ) {
                            Icon(
                                if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Suara"
                            )
                        }
                    }

                    Button(
                        onClick = {
                            GameSoundEffects.playTap()
                            if (isPlayMode) isPlayMode = false else enterPlayMode()
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlayMode) BloxBlue else BambooGreen
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sandbox_toggle_mode_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlayMode) Icons.Rounded.Build else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPlayMode) "Kembali Edit 3D" else "MAINKAN 3D!",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (!isPlayMode) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Menara Obby 3D" to 0, "Jembatan Lava 3D" to 1, "Kanvas Kosong" to 2)) { (label, idx) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                GameSoundEffects.playTap()
                                columns.clear()
                                columns.addAll(createPreset3D(idx))
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        // Bottom Palette (Build) OR 360° Joystick + Jump (Play)
        if (!isPlayMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xDDFFFFFF)
                ) {
                    Text(
                        text = "Ketuk kotak 3D untuk menumpuk hingga 4 blok! Pilih blok:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(SandboxBlock3D.entries) { block ->
                        val selected = selectedBrush == block
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) GrapePurple else Color.White,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .clickable { selectedBrush = block }
                                .testTag("sandbox_brush_${block.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (block == SandboxBlock3D.EMPTY) Color(0xFFCBD5E1) else block.color)
                                )
                                Text(
                                    text = block.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualAnalogJoystick(
                    onMove = { x, y -> joyX = x; joyY = y }
                )
                Surface(
                    shape = CircleShape,
                    color = BambooGreen,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .pointerInput(Unit) { detectTapGestures(onPress = { jumpQueued = true }) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Arsitek Dunia 3D Hebat!",
            subtitle = "Kamu membangun dunia 3D bertingkat dan menaklukkan bendera finis buatanmu sendiri!",
            starsEarned = 4,
            unlockedSticker = PandaSticker.WORLD_CREATOR,
            equippedAccessory = equippedAccessory,
            onPlayAgain = {
                isCompleted = false
                rewardSent = false
                isPlayMode = false
            },
            onBackHome = onBack
        )
    }
}
