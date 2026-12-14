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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow

private data class TycoonUpgrade(
    val id: String,
    val title: String,
    val subtitle: String,
    val cost: Int,
    val incomeBonus: Int,
    val accent: Color
)

private data class ConveyorItem(
    var x: Float,
    val color: Color,
    val upgraded: Boolean = false
)

@Composable
fun TycoonFactoryGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    val upgrades = remember {
        listOf(
            TycoonUpgrade("dropper_berry", "Dropper Stroberi", "Tambah produksi boba stroberi (+8/dtk)", 25, 8, Color(0xFFF43F5E)),
            TycoonUpgrade("dropper_matcha", "Dropper Matcha", "Tambah jalur boba teh hijau (+14/dtk)", 75, 14, Color(0xFF10B981)),
            TycoonUpgrade("laser_x2", "Gerbang Laser x2", "Lipatgandakan nilai setiap boba (+22/dtk)", 150, 22, Color(0xFF06B6D4)),
            TycoonUpgrade("robot_barista", "Robot Barista", "Pelayanan cepat otomatis (+35/dtk)", 280, 35, Color(0xFF8B5CF6)),
            TycoonUpgrade("golden_tank", "Tangki Boba Emas", "Produksi boba legendaris (+55/dtk)", 460, 55, Color(0xFFF59E0B)),
            TycoonUpgrade("royal_statue", "Patung Raja Boba Emas", "Mahakarya akhir untuk menang!", 750, 100, StarYellow)
        )
    }

    var cash by remember { mutableIntStateOf(30) }
    var cashBuffer by remember { mutableFloatStateOf(0f) }
    val ownedUpgrades = remember { mutableStateListOf<String>() }
    val conveyorItems = remember { mutableStateListOf<ConveyorItem>() }
    var beltOffset by remember { mutableFloatStateOf(0f) }
    var spawnAccum by remember { mutableFloatStateOf(0f) }
    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    val baseIncome = 4
    val incomePerSec = baseIncome + upgrades.filter { ownedUpgrades.contains(it.id) }.sumOf { it.incomeBonus }
    val hasLaser = ownedUpgrades.contains("laser_x2")

    fun resetFactory() {
        cash = 30
        cashBuffer = 0f
        ownedUpgrades.clear()
        conveyorItems.clear()
        isCompleted = false
        rewardSent = false
    }

    // Real-time Conveyor & Passive Tycoon Income Loop
    LaunchedEffect(isCompleted) {
        if (isCompleted) return@LaunchedEffect
        var lastNanos = 0L
        while (!isCompleted) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                beltOffset = (beltOffset + dt * 90f) % 40f
                cashBuffer += incomePerSec * dt
                if (cashBuffer >= 1f) {
                    val gained = cashBuffer.toInt()
                    cash += gained
                    cashBuffer -= gained
                }

                // Spawn visual boba candies on conveyor
                val spawnRate = (1.3f - ownedUpgrades.size * 0.16f).coerceAtLeast(0.28f)
                spawnAccum += dt
                if (spawnAccum >= spawnRate) {
                    spawnAccum = 0f
                    val itemColors = listOf(
                        Color(0xFFFB7185),
                        Color(0xFF34D399),
                        Color(0xFF60A5FA),
                        Color(0xFFFBBF24)
                    )
                    conveyorItems.add(
                        ConveyorItem(
                            x = 0.08f,
                            color = itemColors[conveyorItems.size % itemColors.size],
                            upgraded = false
                        )
                    )
                }

                val iter = conveyorItems.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    val nextX = item.x + dt * 0.34f
                    val nowUpgraded = item.upgraded || (hasLaser && nextX >= 0.50f)
                    if (nextX >= 0.90f) {
                        iter.remove()
                    } else {
                        iter.set(item.copy(x = nextX, upgraded = nowUpgraded))
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFFFF7ED), Color(0xFFF3F4F6)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color.White, shadowElevation = 2.dp) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tycoon_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = BambooGreen, shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = Color.White)
                    Text(
                        text = "$$cash",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "(+$incomePerSec/dtk)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Factory, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(18.dp))
                    Text("${ownedUpgrades.size}/${upgrades.size}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Animated Factory Floor Canvas
        Card(
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(186.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1E293B))
                ) {
                    val w = size.width
                    val h = size.height

                    // Floor grid
                    for (gx in 0..10) {
                        drawLine(Color(0xFF334155), Offset(w * gx / 10f, 0f), Offset(w * gx / 10f, h), strokeWidth = 1f)
                    }

                    // Conveyor belt track
                    drawRoundRect(
                        color = Color(0xFF475569),
                        topLeft = Offset(w * 0.06f, h * 0.44f),
                        size = Size(w * 0.88f, h * 0.24f),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    // Moving stripes on conveyor
                    val stripeCount = 9
                    for (i in 0..stripeCount) {
                        val sx = w * 0.08f + ((i * (w * 0.095f) + beltOffset) % (w * 0.80f))
                        drawRoundRect(
                            color = Color(0xFF64748B),
                            topLeft = Offset(sx, h * 0.47f),
                            size = Size(10f, h * 0.18f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    // Dropper Machine on Left
                    drawRoundRect(
                        color = Color(0xFFF43F5E),
                        topLeft = Offset(w * 0.05f, h * 0.14f),
                        size = Size(w * 0.16f, h * 0.32f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )

                    // Optional Laser Upgrader Gate in Middle
                    if (hasLaser) {
                        drawRoundRect(
                            color = Color(0xFF06B6D4),
                            topLeft = Offset(w * 0.46f, h * 0.20f),
                            size = Size(w * 0.08f, h * 0.56f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawLine(
                            color = Color(0xFFA5F3FC),
                            start = Offset(w * 0.50f, h * 0.25f),
                            end = Offset(w * 0.50f, h * 0.68f),
                            strokeWidth = 6f
                        )
                    }

                    // Cash Collector Vault on Right
                    drawRoundRect(
                        color = BambooGreen,
                        topLeft = Offset(w * 0.82f, h * 0.30f),
                        size = Size(w * 0.13f, h * 0.46f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )

                    // Moving Boba Pearls / Candies
                    conveyorItems.forEach { item ->
                        val cx = w * item.x
                        val cy = h * 0.56f
                        val r = if (item.upgraded) 15f else 11f
                        if (item.upgraded) {
                            drawCircle(StarYellow.copy(alpha = 0.45f), r * 1.5f, Offset(cx, cy))
                        }
                        drawCircle(item.color, r, Offset(cx, cy))
                        drawCircle(Color.White.copy(alpha = 0.6f), r * 0.32f, Offset(cx - r * 0.25f, cy - r * 0.25f))
                    }
                }

                // Quick Tap Cash Boost Button on Floor
                Button(
                    onClick = {
                        cash += 12
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HoneyGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp)
                        .height(42.dp)
                        .testTag("tycoon_tap_cash_btn")
                ) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ketuk Cepat (+$12)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Progress toward Final Statue
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Progres Pabrik Boba", style = MaterialTheme.typography.titleSmall)
                Text("${(ownedUpgrades.size * 100 / upgrades.size)}%", style = MaterialTheme.typography.titleSmall, color = BloxBlue)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { ownedUpgrades.size.toFloat() / upgrades.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }

        Spacer(Modifier.height(8.dp))

        // Upgrade Pads List
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(upgrades, key = { it.id }) { up ->
                val isOwned = ownedUpgrades.contains(up.id)
                val canAfford = cash >= up.cost

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOwned) Color(0xFFECFDF5) else Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tycoon_upgrade_${up.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = up.accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isOwned) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isOwned) BambooGreen else up.accent
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(up.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(up.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (isOwned) {
                            Text("AKTIF", style = MaterialTheme.typography.labelLarge, color = BambooGreen, fontWeight = FontWeight.Bold)
                        } else {
                            Button(
                                onClick = {
                                    if (cash >= up.cost) {
                                        cash -= up.cost
                                        ownedUpgrades.add(up.id)
                                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (up.id == "royal_statue" && !rewardSent) {
                                            rewardSent = true
                                            isCompleted = true
                                            onGameCompleted(
                                                GameZone.TYCOON,
                                                "Raja Pabrik Boba",
                                                5L,
                                                PandaSticker.TYCOON_BOSS
                                            )
                                        }
                                    }
                                },
                                enabled = canAfford,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (up.id == "royal_statue") GrapePurple else BambooGreen
                                )
                            ) {
                                Text("$$${up.cost}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Miliarder Pabrik Boba!",
            subtitle = "Kamu berhasil membangun Patung Raja Boba Emas dengan penghasilan $$incomePerSec/detik!",
            starsEarned = 5,
            unlockedSticker = PandaSticker.TYCOON_BOSS,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetFactory() },
            onBackHome = onBack
        )
    }
}
