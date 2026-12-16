package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.GameSoundEffects
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.drawStar
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.GrapeSoft
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkySoft

private enum class ColoringTemplate(val label: String) {
    ROCKET("Roket"),
    CASTLE("Kastil"),
    BUTTERFLY("Kupu-Kupu")
}

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val isNeon: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ColoringStudioScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var template by remember { mutableStateOf(ColoringTemplate.ROCKET) }
    val palette = remember {
        listOf(
            Color(0xFFFF4D6D),
            Color(0xFFFF9F1C),
            Color(0xFFFFD166),
            Color(0xFF2FA84F),
            Color(0xFF3A86FF),
            Color(0xFF8338EC),
            Color(0xFFFF8FAB),
            Color(0xFF282C34)
        )
    }
    var selectedColor by remember { mutableStateOf(palette.first()) }
    var brushWidth by remember { mutableFloatStateOf(22f) }
    var neonMode by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val activePoints = remember { mutableStateListOf<Offset>() }
    var showCelebration by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Studio Gambar & Warna", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("coloring_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { GameSoundEffects.toggleMute() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "Suara"
                        )
                    }
                    IconButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                                GameSoundEffects.playTap()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("coloring_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Urungkan")
                    }
                    IconButton(
                        onClick = {
                            strokes.clear()
                            GameSoundEffects.playTap()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("coloring_clear_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Bersihkan Kanvas")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(SkySoft.copy(alpha = 0.55f), GrapeSoft.copy(alpha = 0.35f), MaterialTheme.colorScheme.background)
                    )
                )
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Template selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColoringTemplate.entries.forEach { t ->
                        FilterChip(
                            selected = template == t,
                            onClick = { template = t },
                            label = { Text(t.label) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("template_${t.name.lowercase()}")
                        )
                    }
                }

                // Drawing Canvas
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = if (neonMode) Color(0xFF0F172A) else Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .testTag("coloring_canvas")
                            .pointerInput(selectedColor, brushWidth, neonMode) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activePoints.clear()
                                        activePoints.add(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activePoints.add(change.position)
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            strokes.add(
                                                DrawStroke(
                                                    points = activePoints.toList(),
                                                    color = selectedColor,
                                                    width = brushWidth,
                                                    isNeon = neonMode
                                                )
                                            )
                                            activePoints.clear()
                                            GameSoundEffects.playTap()
                                        }
                                    },
                                    onDragCancel = {
                                        activePoints.clear()
                                    }
                                )
                            }
                    ) {
                        // Draw User Strokes Underneath Outlines
                        val drawLineList = { pts: List<Offset>, color: Color, width: Float, isNeon: Boolean ->
                            if (pts.size == 1) {
                                if (isNeon) drawCircle(color.copy(alpha = 0.28f), width * 0.9f, pts.first())
                                drawCircle(color, width / 2f, pts.first())
                                if (isNeon) drawCircle(Color.White.copy(alpha = 0.7f), width * 0.2f, pts.first())
                            } else if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].x, pts[i].y)
                                    }
                                }
                                if (isNeon) {
                                    drawPath(
                                        path = path,
                                        color = color.copy(alpha = 0.28f),
                                        style = Stroke(width = width * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = color,
                                    style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                if (isNeon) {
                                    drawPath(
                                        path = path,
                                        color = Color.White.copy(alpha = 0.72f),
                                        style = Stroke(width = width * 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }

                        strokes.forEach { s -> drawLineList(s.points, s.color, s.width, s.isNeon) }
                        drawLineList(activePoints, selectedColor, brushWidth, neonMode)

                        // Draw Crisp Template Outline On Top
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outlineStroke = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val outlineColor = if (neonMode) Color(0xFFE2E8F0) else Color(0xFF282C34)

                        when (template) {
                            ColoringTemplate.ROCKET -> {
                                val body = Path().apply {
                                    moveTo(cx, cy - 115f)
                                    quadraticTo(cx + 68f, cy - 45f, cx + 48f, cy + 70f)
                                    lineTo(cx - 48f, cy + 70f)
                                    quadraticTo(cx - 68f, cy - 45f, cx, cy - 115f)
                                    close()
                                }
                                drawPath(body, outlineColor, style = outlineStroke)
                                drawCircle(outlineColor, 26f, Offset(cx, cy - 22f), style = outlineStroke)
                                val leftFin = Path().apply {
                                    moveTo(cx - 48f, cy + 30f)
                                    lineTo(cx - 90f, cy + 85f)
                                    lineTo(cx - 42f, cy + 70f)
                                    close()
                                }
                                val rightFin = Path().apply {
                                    moveTo(cx + 48f, cy + 30f)
                                    lineTo(cx + 90f, cy + 85f)
                                    lineTo(cx + 42f, cy + 70f)
                                    close()
                                }
                                drawPath(leftFin, outlineColor, style = outlineStroke)
                                drawPath(rightFin, outlineColor, style = outlineStroke)
                                drawStar(Offset(cx - 135f, cy - 75f), 20f, Color(0xFFFFD166))
                                drawStar(Offset(cx + 135f, cy - 60f), 18f, Color(0xFFFFD166))
                            }
                            ColoringTemplate.CASTLE -> {
                                drawRoundRect(outlineColor, Offset(cx - 95f, cy - 20f), Size(190f, 110f), CornerRadius(12f, 12f), style = outlineStroke)
                                drawRoundRect(outlineColor, Offset(cx - 125f, cy - 55f), Size(46f, 145f), CornerRadius(8f, 8f), style = outlineStroke)
                                drawRoundRect(outlineColor, Offset(cx + 79f, cy - 55f), Size(46f, 145f), CornerRadius(8f, 8f), style = outlineStroke)
                                drawRoundRect(outlineColor, Offset(cx - 28f, cy + 28f), Size(56f, 62f), CornerRadius(28f, 28f), style = outlineStroke)
                                val roof = Path().apply {
                                    moveTo(cx - 45f, cy - 20f)
                                    lineTo(cx, cy - 95f)
                                    lineTo(cx + 45f, cy - 20f)
                                    close()
                                }
                                drawPath(roof, outlineColor, style = outlineStroke)
                            }
                            ColoringTemplate.BUTTERFLY -> {
                                drawOval(outlineColor, Offset(cx - 120f, cy - 85f), Size(110f, 95f), style = outlineStroke)
                                drawOval(outlineColor, Offset(cx + 10f, cy - 85f), Size(110f, 95f), style = outlineStroke)
                                drawOval(outlineColor, Offset(cx - 95f, cy + 5f), Size(85f, 75f), style = outlineStroke)
                                drawOval(outlineColor, Offset(cx + 10f, cy + 5f), Size(85f, 75f), style = outlineStroke)
                                drawRoundRect(outlineColor, Offset(cx - 14f, cy - 75f), Size(28f, 150f), CornerRadius(14f, 14f), style = outlineStroke)
                            }
                        }
                    }
                }

                // Color Palette
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    palette.forEachIndexed { index, color ->
                        val active = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (active) 4.dp else 2.dp,
                                    color = if (active) Color(0xFF222B24) else Color.White,
                                    shape = CircleShape
                                )
                                .testTag("color_swatch_$index")
                                .clickable {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    GameSoundEffects.playTap()
                                    selectedColor = color
                                }
                        )
                    }
                }

                // Brush size + Neon Glow mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Kecil" to 12f, "Sedang" to 22f, "Besar" to 36f).forEach { (label, w) ->
                        FilterChip(
                            selected = brushWidth == w,
                            onClick = {
                                GameSoundEffects.playTap()
                                brushWidth = w
                            },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )
                    }
                    FilterChip(
                        selected = neonMode,
                        onClick = {
                            GameSoundEffects.playUpgrade()
                            neonMode = !neonMode
                        },
                        leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Neon") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("coloring_neon_chip")
                    )
                }

                Button(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        GameSoundEffects.playVictory()
                        onGameCompleted(
                            GameZone.COLORING,
                            "Lukisan ${template.label}",
                            3L,
                            PandaSticker.LITTLE_ARTIST
                        )
                        showCelebration = true
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GrapePurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("coloring_finish_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Karya & Ambil Bintang!", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showCelebration) {
        CelebrationOverlay(
            title = "Karya Penuh Warna!",
            subtitle = "Lukisan ${template.label} buatanmu sungguh indah dan kreatif!",
            starsEarned = 3,
            unlockedSticker = PandaSticker.LITTLE_ARTIST,
            equippedAccessory = equippedAccessory,
            onPlayAgain = {
                strokes.clear()
                showCelebration = false
            },
            onBackHome = {
                showCelebration = false
                onBack()
            }
        )
    }
}
