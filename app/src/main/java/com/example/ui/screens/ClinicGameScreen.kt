package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.GameSoundEffects
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.theme.BambooLight
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.HoneyWarm
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkySoft

private enum class ClinicPatient(val patientName: String, val furColor: Color, val accentColor: Color, val complaint: String) {
    BUNNY("Kelinci Lulu", Color(0xFFFFF8F0), Color(0xFFFFB5C2), "Lulu tergores di taman dan butuh pemeriksaan lembut!"),
    KITTY("Kucing Mochi", Color(0xFFFFDDA1), Color(0xFFFF9F1C), "Mochi sedikit demam setelah kehujanan!"),
    DUCK("Bebek Kwek", Color(0xFFFFE66D), Color(0xFFFF9F1C), "Kwek butuh cek detak jantung dan plester bintang!")
}

private data class DoctorTool(val id: String, val label: String, val icon: ImageVector, val color: Color, val feedback: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var patientIndex by remember { mutableIntStateOf(0) }
    val patient = ClinicPatient.entries[patientIndex % ClinicPatient.entries.size]
    val completedTools = remember { mutableStateListOf<String>() }
    var statusBanner by remember { mutableStateOf(patient.complaint) }
    var showCelebration by remember { mutableStateOf(false) }

    val tools = remember {
        listOf(
            DoctorTool("stethoscope", "Stetoskop", Icons.Rounded.Favorite, BerryCoral, "Deg-deg! Detak jantung terdengar sehat!"),
            DoctorTool("thermometer", "Termometer", Icons.Rounded.Thermostat, SkyBlue, "Suhu tubuhnya sudah kembali normal!"),
            DoctorTool("bandage", "Plester Bintang", Icons.Rounded.Healing, Color(0xFF2FA84F), "Plester bintang terpasang! Luka langsung nyaman!")
        )
    }

    val isHealed = completedTools.size == tools.size

    val pulseAnim = rememberInfiniteTransition(label = "clinic_pulse")
    val heartScale by pulseAnim.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heart_scale"
    )

    fun resetForNextPatient(advance: Boolean) {
        if (advance) {
            patientIndex = (patientIndex + 1) % ClinicPatient.entries.size
        }
        completedTools.clear()
        statusBanner = ClinicPatient.entries[patientIndex].complaint
        showCelebration = false
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Klinik Hewan Ramah", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clinic_back_button")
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
                        listOf(BambooLight.copy(alpha = 0.45f), MaterialTheme.colorScheme.background)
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Patient Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClinicPatient.entries.forEachIndexed { idx, p ->
                        val active = idx == patientIndex
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .testTag("patient_tab_${p.name.lowercase()}")
                                .clickable {
                                    GameSoundEffects.playTap()
                                    patientIndex = idx
                                    completedTools.clear()
                                    statusBanner = p.complaint
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = p.patientName.substringAfter(" "),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Examination Canvas
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            val cx = size.width / 2f
                            val cy = size.height * 0.56f

                            // Mint Clinic Cushion
                            drawRoundRect(
                                color = Color(0xFFB7E4C7),
                                topLeft = Offset(cx - 165f, size.height * 0.72f),
                                size = Size(330f, 56f),
                                cornerRadius = CornerRadius(28f, 28f)
                            )

                            // Animal Ears / Crest
                            when (patient) {
                                ClinicPatient.BUNNY -> {
                                    drawOval(patient.furColor, Offset(cx - 64f, cy - 160f), Size(40f, 105f))
                                    drawOval(patient.furColor, Offset(cx + 24f, cy - 160f), Size(40f, 105f))
                                    drawOval(patient.accentColor, Offset(cx - 54f, cy - 142f), Size(20f, 70f))
                                    drawOval(patient.accentColor, Offset(cx + 34f, cy - 142f), Size(20f, 70f))
                                }
                                ClinicPatient.KITTY -> {
                                    val leftEar = Path().apply {
                                        moveTo(cx - 72f, cy - 55f)
                                        lineTo(cx - 88f, cy - 122f)
                                        lineTo(cx - 28f, cy - 86f)
                                        close()
                                    }
                                    val rightEar = Path().apply {
                                        moveTo(cx + 72f, cy - 55f)
                                        lineTo(cx + 88f, cy - 122f)
                                        lineTo(cx + 28f, cy - 86f)
                                        close()
                                    }
                                    drawPath(leftEar, patient.furColor)
                                    drawPath(rightEar, patient.furColor)
                                }
                                ClinicPatient.DUCK -> {
                                    drawCircle(patient.furColor, 26f, Offset(cx, cy - 92f))
                                }
                            }

                            // Animal Body & Head
                            drawOval(patient.furColor, Offset(cx - 72f, cy + 16f), Size(144f, 104f))
                            drawCircle(patient.furColor, 82f, Offset(cx, cy - 24f))
                            drawCircle(Color(0x18000000), 82f, Offset(cx, cy - 24f), style = Stroke(2.5f))

                            // Eyes
                            drawCircle(Color(0xFF222B24), 10f, Offset(cx - 30f, cy - 34f))
                            drawCircle(Color(0xFF222B24), 10f, Offset(cx + 30f, cy - 34f))
                            drawCircle(Color.White, 4f, Offset(cx - 33f, cy - 38f))
                            drawCircle(Color.White, 4f, Offset(cx + 27f, cy - 38f))

                            // Blush
                            drawOval(Color(0xFFFF8FAB), Offset(cx - 64f, cy - 14f), Size(28f, 16f))
                            drawOval(Color(0xFFFF8FAB), Offset(cx + 36f, cy - 14f), Size(28f, 16f))

                            // Nose / Beak & Mouth
                            if (patient == ClinicPatient.DUCK) {
                                drawOval(Color(0xFFFF9F1C), Offset(cx - 26f, cy - 18f), Size(52f, 26f))
                            } else {
                                drawCircle(Color(0xFFFF758F), 9f, Offset(cx, cy - 14f))
                                val mouth = Path().apply {
                                    if (isHealed) {
                                        moveTo(cx - 20f, cy + 4f)
                                        quadraticTo(cx, cy + 22f, cx + 20f, cy + 4f)
                                    } else {
                                        moveTo(cx - 16f, cy + 12f)
                                        quadraticTo(cx, cy + 2f, cx + 16f, cy + 12f)
                                    }
                                }
                                drawPath(mouth, Color(0xFF222B24), style = Stroke(5f, cap = StrokeCap.Round))
                            }

                            // Band-aid visual when bandage tool used
                            if (completedTools.contains("bandage")) {
                                drawRoundRect(
                                    color = Color(0xFFFFD166),
                                    topLeft = Offset(cx + 22f, cy + 38f),
                                    size = Size(44f, 18f),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }

                            // Floating Heart when stethoscope checked
                            if (completedTools.contains("stethoscope")) {
                                drawCircle(
                                    color = BerryCoral.copy(alpha = 0.25f),
                                    radius = 28f * heartScale,
                                    center = Offset(cx - 105f, cy - 75f)
                                )
                                drawCircle(
                                    color = BerryCoral,
                                    radius = 14f * heartScale,
                                    center = Offset(cx - 105f, cy - 75f)
                                )
                            }

                            // Thermometer indicator
                            if (completedTools.contains("thermometer")) {
                                drawRoundRect(
                                    color = SkySoft,
                                    topLeft = Offset(cx + 95f, cy - 95f),
                                    size = Size(22f, 64f),
                                    cornerRadius = CornerRadius(11f, 11f)
                                )
                                drawCircle(
                                    color = Color(0xFF2FA84F),
                                    radius = 12f,
                                    center = Offset(cx + 106f, cy - 36f)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isHealed) BambooLight else HoneyWarm,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF1F2A22),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // Doctor Tools Tray
                Text(
                    text = "Pilih Alat Dokter (${completedTools.size}/3)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    tools.forEach { tool ->
                        val done = completedTools.contains(tool.id)
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clinic_tool_${tool.id}")
                                .clickable(enabled = !done) {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    completedTools.add(tool.id)
                                    if (completedTools.size == tools.size) {
                                        GameSoundEffects.playUpgrade()
                                    } else {
                                        GameSoundEffects.playCoin()
                                    }
                                    statusBanner = tool.feedback
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = tool.color.copy(alpha = 0.18f),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (done) Icons.Rounded.CheckCircle else tool.icon,
                                            contentDescription = tool.label,
                                            tint = tool.color,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (isHealed) {
                    Button(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            GameSoundEffects.playVictory()
                            onGameCompleted(
                                GameZone.CLINIC,
                                "Merawat ${patient.patientName}",
                                3L,
                                PandaSticker.KIND_DOCTOR
                            )
                            showCelebration = true
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("clinic_finish_button")
                    ) {
                        Icon(Icons.Rounded.MedicalServices, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Selesai Merawat! Ambil Bintang", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showCelebration) {
        CelebrationOverlay(
            title = "Dokter Poko Hebat!",
            subtitle = "${patient.patientName} sekarang sudah sembuh dan ceria kembali!",
            starsEarned = 3,
            unlockedSticker = PandaSticker.KIND_DOCTOR,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetForNextPatient(advance = true) },
            onBackHome = {
                showCelebration = false
                onBack()
            }
        )
    }
}
