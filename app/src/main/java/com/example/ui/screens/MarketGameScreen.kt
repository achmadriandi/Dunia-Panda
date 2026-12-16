package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBasket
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.GameSoundEffects
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.theme.BambooLight
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyWarm

private enum class MarketItem(val id: String, val label: String, val color: Color) {
    APPLE("apple", "Apel", Color(0xFFFF4D6D)),
    BANANA("banana", "Pisang", Color(0xFFFFD166)),
    CARROT("carrot", "Wortel", Color(0xFFFF8800)),
    MILK("milk", "Susu", Color(0xFF8ECAE6)),
    BREAD("bread", "Roti", Color(0xFFD4A373)),
    ORANGE("orange", "Jeruk", Color(0xFFFF9F1C))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarketGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var missionIndex by remember { mutableIntStateOf(0) }
    val missions = remember {
        listOf(
            mapOf(MarketItem.APPLE to 2, MarketItem.MILK to 1, MarketItem.BANANA to 2),
            mapOf(MarketItem.CARROT to 2, MarketItem.BREAD to 1, MarketItem.ORANGE to 2),
            mapOf(MarketItem.APPLE to 1, MarketItem.CARROT to 2, MarketItem.MILK to 2)
        )
    }
    val currentTargets = missions[missionIndex % missions.size]
    val basketCounts = remember { mutableStateMapOf<MarketItem, Int>() }
    var feedbackText by remember { mutableStateOf("Ketuk buah dan makanan sesuai daftar belanja Poko!") }
    var streak by remember { mutableIntStateOf(0) }
    var showCelebration by remember { mutableStateOf(false) }

    val allCollected = currentTargets.all { (item, needed) -> (basketCounts[item] ?: 0) >= needed }

    fun resetMission(next: Boolean) {
        if (next) missionIndex = (missionIndex + 1) % missions.size
        basketCounts.clear()
        streak = 0
        feedbackText = "Ketuk buah dan makanan sesuai daftar belanja Poko!"
        showCelebration = false
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Pasar Buah & Sayur", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("market_back_button")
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
                            GameSoundEffects.playTap()
                            resetMission(next = true)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Daftar Belanja Baru")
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
                        listOf(HoneyWarm.copy(alpha = 0.55f), MaterialTheme.colorScheme.background)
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Shopping List Card
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingBasket, contentDescription = null, tint = HoneyGold)
                                Text("Daftar Belanja Poko", style = MaterialTheme.typography.titleLarge)
                            }
                            if (streak >= 2) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFEF3C7)) {
                                    Text(
                                        text = "🔥 x$streak",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currentTargets.forEach { (item, needed) ->
                                val got = basketCounts[item] ?: 0
                                val done = got >= needed
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (done) BambooLight else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (done) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Lengkap",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "${item.label}: $got/$needed",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = feedbackText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Shelf Grid (2 columns)
                val shelfItems = MarketItem.entries
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    shelfItems.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { item ->
                                val needed = currentTargets[item] ?: 0
                                val current = basketCounts[item] ?: 0
                                val isCompleted = needed > 0 && current >= needed

                                Card(
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isCompleted) BambooLight.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(24.dp))
                                        .testTag("market_item_${item.id}")
                                        .clickable {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (needed == 0) {
                                                streak = 0
                                                GameSoundEffects.playHit()
                                                feedbackText = "Wah, ${item.label} belum ada di daftar Poko!"
                                            } else if (current >= needed) {
                                                GameSoundEffects.playTap()
                                                feedbackText = "${item.label} sudah cukup di keranjang!"
                                            } else {
                                                val nextCount = current + 1
                                                basketCounts[item] = nextCount
                                                streak += 1
                                                GameSoundEffects.playCoin()
                                                feedbackText = "Bagus! Kamu memasukkan ${item.label} ($nextCount/$needed) ke keranjang."
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MarketItemCanvas(item = item, modifier = Modifier.size(68.dp))
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (allCollected) {
                    Button(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            GameSoundEffects.playVictory()
                            val bonusStars = if (streak >= 4) 4L else 3L
                            onGameCompleted(
                                GameZone.MARKET,
                                "Belanja Cerdas #${missionIndex + 1}",
                                bonusStars,
                                PandaSticker.SMART_SHOPPER
                            )
                            showCelebration = true
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("market_checkout_button")
                    ) {
                        Icon(Icons.Rounded.PointOfSale, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Bayar di Kasir & Ambil Bintang!", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showCelebration) {
        CelebrationOverlay(
            title = "Belanja Selesai!",
            subtitle = "Hebat! Semua buah & makanan di keranjang sudah sesuai daftar!",
            starsEarned = 3,
            unlockedSticker = PandaSticker.SMART_SHOPPER,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetMission(next = true) },
            onBackHome = {
                showCelebration = false
                onBack()
            }
        )
    }
}

@Composable
private fun MarketItemCanvas(item: MarketItem, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (item) {
            MarketItem.APPLE -> {
                drawCircle(item.color, size.minDimension * 0.34f, Offset(cx, cy + 4f))
                drawOval(Color(0xFF2FA84F), Offset(cx + 2f, cy - 34f), Size(22f, 12f))
            }
            MarketItem.BANANA -> {
                drawArc(
                    color = item.color,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - 32f, cy - 26f),
                    size = Size(64f, 52f),
                    style = Stroke(width = 18f, cap = StrokeCap.Round)
                )
            }
            MarketItem.CARROT -> {
                drawRoundRect(
                    color = item.color,
                    topLeft = Offset(cx - 14f, cy - 14f),
                    size = Size(28f, 48f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawOval(Color(0xFF2FA84F), Offset(cx - 12f, cy - 32f), Size(24f, 20f))
            }
            MarketItem.MILK -> {
                drawRoundRect(
                    color = Color(0xFFE0F4FF),
                    topLeft = Offset(cx - 18f, cy - 22f),
                    size = Size(36f, 54f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFF3A86FF),
                    topLeft = Offset(cx - 14f, cy - 32f),
                    size = Size(28f, 12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            MarketItem.BREAD -> {
                drawRoundRect(
                    color = item.color,
                    topLeft = Offset(cx - 30f, cy - 16f),
                    size = Size(60f, 38f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
            }
            MarketItem.ORANGE -> {
                drawCircle(item.color, size.minDimension * 0.34f, Offset(cx, cy))
                drawCircle(Color(0xFF2FA84F), 7f, Offset(cx, cy - 26f))
            }
        }
    }
}
