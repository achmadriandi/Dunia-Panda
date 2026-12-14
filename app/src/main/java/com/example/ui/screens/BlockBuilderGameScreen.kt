package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.drawStar
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow

private enum class SandboxBlock(val label: String, val color: Color) {
    EMPTY("Hapus", Color.Transparent),
    GRASS("Rumput", Color(0xFF22C55E)),
    BRICK("Pelangi", Color(0xFF8B5CF6)),
    BOUNCE("Trampolin", ElectricCyan),
    LAVA("Lava", LavaRed),
    COIN("Koin", StarYellow),
    GOAL("Finis", Color(0xFFF59E0B))
}

private const val GRID_COLS = 10
private const val GRID_ROWS = 7

@Composable
fun BlockBuilderGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    fun createStarterGrid(template: Int): List<SandboxBlock> {
        val cells = MutableList(GRID_COLS * GRID_ROWS) { SandboxBlock.EMPTY }
        fun set(c: Int, r: Int, b: SandboxBlock) {
            if (c in 0 until GRID_COLS && r in 0 until GRID_ROWS) cells[r * GRID_COLS + c] = b
        }
        // Starter ground & Goal
        set(0, 6, SandboxBlock.GRASS)
        set(1, 6, SandboxBlock.GRASS)
        if (template == 0) {
            // Obby Tower Preset
            set(2, 6, SandboxBlock.LAVA); set(3, 6, SandboxBlock.LAVA)
            set(4, 5, SandboxBlock.BRICK); set(5, 5, SandboxBlock.BOUNCE)
            set(7, 3, SandboxBlock.GRASS); set(8, 3, SandboxBlock.COIN)
            set(9, 2, SandboxBlock.GOAL)
        } else if (template == 1) {
            // Lava Bridge Preset
            for (c in 2..7) set(c, 6, SandboxBlock.LAVA)
            set(2, 4, SandboxBlock.BRICK); set(4, 4, SandboxBlock.COIN)
            set(5, 4, SandboxBlock.BRICK); set(7, 4, SandboxBlock.BOUNCE)
            set(9, 2, SandboxBlock.GOAL)
        } else {
            // Minimal Blank Starter
            set(9, 6, SandboxBlock.GOAL)
        }
        return cells
    }

    val grid = remember { mutableStateListOf<SandboxBlock>().apply { addAll(createStarterGrid(0)) } }
    var selectedBrush by remember { mutableStateOf(SandboxBlock.BRICK) }
    var isPlayMode by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Play Mode Physics State (in Grid Units: x in 0..10, y in 0..7)
    var pX by remember { mutableFloatStateOf(0.8f) }
    var pY by remember { mutableFloatStateOf(4.8f) }
    var vY by remember { mutableFloatStateOf(0f) }
    var grounded by remember { mutableStateOf(false) }
    var moveLeft by remember { mutableStateOf(false) }
    var moveRight by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    val collectedCoinCells = remember { mutableStateListOf<Int>() }

    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun enterPlayMode() {
        pX = 0.8f
        pY = 4.6f
        vY = 0f
        grounded = false
        collectedCoinCells.clear()
        isPlayMode = true
    }

    LaunchedEffect(isPlayMode, isCompleted) {
        if (!isPlayMode || isCompleted) return@LaunchedEffect
        var lastNanos = 0L
        while (isPlayMode && !isCompleted) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos

                val dir = (if (moveRight) 1f else 0f) - (if (moveLeft) 1f else 0f)
                pX = (pX + dir * 4.4f * dt).coerceIn(0.25f, GRID_COLS - 0.25f)

                if (jumpQueued && grounded) {
                    vY = -8.6f
                    grounded = false
                    jumpQueued = false
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpQueued = false
                }

                val prevBottom = pY + 0.72f
                vY = (vY + 18.5f * dt).coerceAtMost(12f)
                pY += vY * dt
                val newBottom = pY + 0.72f

                grounded = false
                val colStart = ((pX - 0.22f).toInt()).coerceIn(0, GRID_COLS - 1)
                val colEnd = ((pX + 0.22f).toInt()).coerceIn(0, GRID_COLS - 1)
                val rowTop = (pY.toInt()).coerceIn(0, GRID_ROWS - 1)
                val rowBottom = (newBottom.toInt()).coerceIn(0, GRID_ROWS - 1)

                for (r in rowTop..rowBottom) {
                    for (c in colStart..colEnd) {
                        val idx = r * GRID_COLS + c
                        val block = grid[idx]
                        when (block) {
                            SandboxBlock.GRASS, SandboxBlock.BRICK, SandboxBlock.BOUNCE -> {
                                if (vY >= 0f && prevBottom <= r + 0.30f && newBottom >= r.toFloat()) {
                                    pY = r - 0.72f
                                    if (block == SandboxBlock.BOUNCE) {
                                        vY = -11.4f
                                        grounded = false
                                    } else {
                                        vY = 0f
                                        grounded = true
                                    }
                                }
                            }
                            SandboxBlock.LAVA -> {
                                // Respawn at start
                                pX = 0.8f; pY = 4.6f; vY = 0f
                            }
                            SandboxBlock.COIN -> {
                                if (!collectedCoinCells.contains(idx)) {
                                    collectedCoinCells.add(idx)
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            SandboxBlock.GOAL -> {
                                isCompleted = true
                                if (!rewardSent) {
                                    rewardSent = true
                                    onGameCompleted(
                                        GameZone.SANDBOX,
                                        "Menang di Dunia Buatan Sendiri",
                                        4L,
                                        PandaSticker.WORLD_CREATOR
                                    )
                                }
                            }
                            SandboxBlock.EMPTY -> Unit
                        }
                    }
                }

                if (pY > GRID_ROWS + 0.5f) {
                    pX = 0.8f; pY = 4.6f; vY = 0f
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFF8FAFC))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header with Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color.White, shadowElevation = 2.dp) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sandbox_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            }

            Button(
                onClick = {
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
                    text = if (isPlayMode) "Kembali Edit" else "MAINKAN DUNIAKU!",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Template Presets (only in Build Mode)
        if (!isPlayMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Menara Obby", "Jembatan Lava", "Kanvas Kosong").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            grid.clear()
                            grid.addAll(createStarterGrid(idx))
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        // Interactive Grid Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE))))
                .border(2.dp, Color.White, RoundedCornerShape(24.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(isPlayMode, selectedBrush) {
                    if (!isPlayMode) {
                        detectTapGestures { offset ->
                            val cellW = canvasSize.width / GRID_COLS.toFloat()
                            val cellH = canvasSize.height / GRID_ROWS.toFloat()
                            val col = (offset.x / cellW).toInt().coerceIn(0, GRID_COLS - 1)
                            val row = (offset.y / cellH).toInt().coerceIn(0, GRID_ROWS - 1)
                            grid[row * GRID_COLS + col] = selectedBrush
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / GRID_COLS.toFloat()
                val cellH = size.height / GRID_ROWS.toFloat()

                // Subtle grid lines in Build mode
                if (!isPlayMode) {
                    for (c in 1 until GRID_COLS) {
                        drawLine(Color(0x330F172A), Offset(c * cellW, 0f), Offset(c * cellW, size.height), strokeWidth = 1.5f)
                    }
                    for (r in 1 until GRID_ROWS) {
                        drawLine(Color(0x330F172A), Offset(0f, r * cellH), Offset(size.width, r * cellH), strokeWidth = 1.5f)
                    }
                }

                for (r in 0 until GRID_ROWS) {
                    for (c in 0 until GRID_COLS) {
                        val idx = r * GRID_COLS + c
                        val block = grid[idx]
                        val x = c * cellW
                        val y = r * cellH
                        when (block) {
                            SandboxBlock.EMPTY -> Unit
                            SandboxBlock.COIN -> {
                                if (!isPlayMode || !collectedCoinCells.contains(idx)) {
                                    drawStar(Offset(x + cellW / 2f, y + cellH / 2f), minOf(cellW, cellH) * 0.34f, StarYellow)
                                }
                            }
                            SandboxBlock.GOAL -> {
                                drawLine(Color(0xFF1E293B), Offset(x + cellW * 0.3f, y + cellH * 0.1f), Offset(x + cellW * 0.3f, y + cellH), strokeWidth = 5f)
                                drawRoundRect(Color(0xFFF59E0B), Offset(x + cellW * 0.3f, y + cellH * 0.1f), Size(cellW * 0.55f, cellH * 0.4f), CornerRadius(6f, 6f))
                            }
                            else -> {
                                drawRoundRect(
                                    color = block.color,
                                    topLeft = Offset(x + 2f, y + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.28f),
                                    topLeft = Offset(x + 6f, y + 4f),
                                    size = Size(cellW - 12f, 5f),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }
                    }
                }

                // Poko sprite in Play Mode
                if (isPlayMode) {
                    val sx = pX * cellW
                    val sy = pY * cellH
                    drawRoundRect(BloxBlue, Offset(sx - cellW * 0.24f, sy + cellH * 0.34f), Size(cellW * 0.48f, cellH * 0.36f), CornerRadius(6f, 6f))
                    drawRoundRect(Color.White, Offset(sx - cellW * 0.26f, sy), Size(cellW * 0.52f, cellH * 0.42f), CornerRadius(8f, 8f))
                    drawRoundRect(Color(0xFF0F172A), Offset(sx - cellW * 0.26f, sy), Size(cellW * 0.52f, cellH * 0.42f), CornerRadius(8f, 8f), style = Stroke(width = 2.5f))
                }
            }
        }

        // Bottom Palette (Build Mode) OR Jump Controls (Play Mode)
        if (!isPlayMode) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(SandboxBlock.entries) { block ->
                    val selected = selectedBrush == block
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) GrapePurple else Color.White,
                        shadowElevation = 2.dp,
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
                                    .background(if (block == SandboxBlock.EMPTY) Color(0xFFCBD5E1) else block.color)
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
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SandboxHoldButton(moveLeft, { moveLeft = it }, Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Kiri")
                    SandboxHoldButton(moveRight, { moveRight = it }, Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Kanan")
                }
                Surface(
                    shape = CircleShape,
                    color = BambooGreen,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .pointerInput(Unit) { detectTapGestures(onPress = { jumpQueued = true }) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Arsitek Dunia Hebat!",
            subtitle = "Kamu membangun arena dan menaklukkan bendera finis buatanmu sendiri!",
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

@Composable
private fun SandboxHoldButton(
    isPressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String
) {
    Surface(
        shape = CircleShape,
        color = if (isPressed) BloxBlue else Color.White,
        shadowElevation = 5.dp,
        modifier = Modifier
            .size(64.dp)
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
            Icon(icon, contentDescription = description, tint = if (isPressed) Color.White else Color(0xFF0F172A), modifier = Modifier.size(34.dp))
        }
    }
}
