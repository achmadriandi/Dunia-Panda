package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Pets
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SimPet(
    val name: String,
    val rarity: String,
    val power: Int,
    val color: Color
)

private data class BreakableNode(
    val id: Int,
    val title: String,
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
    onBack: () -> Unit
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
    var crystalsBroken by remember { mutableIntStateOf(0) }
    val ownedPets = remember {
        mutableStateListOf(SimPet("Anak Panda Mini", "Pemula", 6, Color(0xFF22C55E)))
    }
    var lastHatchedText by remember { mutableStateOf("Ketuk peti/kristal di arena untuk menambang permata!") }
    var animTime by remember { mutableFloatStateOf(0f) }

    val nodes = remember {
        mutableStateListOf(
            BreakableNode(1, "Koin Emas", 24, 24, 18, StarYellow),
            BreakableNode(2, "Peti Harta", 50, 50, 38, HoneyGold),
            BreakableNode(3, "Kristal Biru", 95, 95, 72, ElectricCyan),
            BreakableNode(4, "Permata Raja Pelangi", 220, 220, 180, GrapePurple, isBoss = true)
        )
    }

    var isCompleted by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    val teamPower = ownedPets.sortedByDescending { it.power }.take(4).sumOf { it.power }

    fun resetPetsGame() {
        gems = 20
        crystalsBroken = 0
        ownedPets.clear()
        ownedPets.add(SimPet("Anak Panda Mini", "Pemula", 6, Color(0xFF22C55E)))
        nodes.clear()
        nodes.addAll(
            listOf(
                BreakableNode(1, "Koin Emas", 24, 24, 18, StarYellow),
                BreakableNode(2, "Peti Harta", 50, 50, 38, HoneyGold),
                BreakableNode(3, "Kristal Biru", 95, 95, 72, ElectricCyan),
                BreakableNode(4, "Permata Raja Pelangi", 220, 220, 180, GrapePurple, isBoss = true)
            )
        )
        lastHatchedText = "Ketuk peti/kristal di arena untuk menambang permata!"
        isCompleted = false
        rewardSent = false
    }

    LaunchedEffect(isCompleted) {
        var lastNanos = 0L
        while (!isCompleted) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                animTime += dt
            }
        }
    }

    fun hitNode(index: Int) {
        val node = nodes[index]
        val nextHp = node.hp - teamPower
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (nextHp <= 0) {
            gems += node.rewardGems
            crystalsBroken += 1
            if (node.isBoss && !rewardSent) {
                rewardSent = true
                isCompleted = true
                onGameCompleted(
                    GameZone.PETS,
                    "Hancurkan Permata Raja (${ownedPets.size} Pet)",
                    5L,
                    PandaSticker.PET_MASTER
                )
            } else {
                // Respawn broken chest/crystal stronger & richer
                nodes[index] = node.copy(
                    maxHp = (node.maxHp * 1.25f).toInt(),
                    hp = (node.maxHp * 1.25f).toInt(),
                    rewardGems = (node.rewardGems * 1.25f).toInt()
                )
            }
        } else {
            nodes[index] = node.copy(hp = nextHp)
        }
    }

    fun hatchEgg(cost: Int, pool: List<SimPet>) {
        if (gems < cost) return
        gems -= cost
        val pet = pool[Random.nextInt(pool.size)]
        ownedPets.add(pet)
        lastHatchedText = "Yeay! Kamu menetaskan ${pet.name} (${pet.rarity}, Kekuatan +${pet.power})!"
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFECFDF5), Color(0xFFE0F2FE))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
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
                        .testTag("pets_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = BloxBlue, shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Diamond, contentDescription = null, tint = Color(0xFF67E8F9), modifier = Modifier.size(20.dp))
                    Text("$gems Permata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 2.dp) {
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

        // Orbiting Pet Meadow Preview Canvas
        Card(
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFFBBF7D0), Color(0xFF86EFAC))))
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    // Poko center
                    drawCircle(Color(0xFF1E293B), 28f, Offset(cx, cy))
                    drawCircle(Color.White, 22f, Offset(cx, cy))
                    drawCircle(Color(0xFF1E293B), 4.5f, Offset(cx - 7f, cy - 3f))
                    drawCircle(Color(0xFF1E293B), 4.5f, Offset(cx + 7f, cy - 3f))

                    // Orbiting equipped pets (up to 4)
                    val active = ownedPets.sortedByDescending { it.power }.take(4)
                    active.forEachIndexed { idx, pet ->
                        val angle = animTime * 1.9f + idx * (2f * Math.PI.toFloat() / active.size)
                        val px = cx + cos(angle) * 74f
                        val py = cy + sin(angle) * 40f
                        drawRoundRect(
                            color = pet.color,
                            topLeft = Offset(px - 15f, py - 15f),
                            size = Size(30f, 30f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawCircle(Color(0xFF0F172A), 3f, Offset(px - 5f, py - 3f))
                        drawCircle(Color(0xFF0F172A), 3f, Offset(px + 5f, py - 3f))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xCCFFFFFF),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                ) {
                    Text(
                        text = lastHatchedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Breakable Chests / Crystals Grid (2x2)
        Text("Ketuk Target untuk Hancurkan!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            nodes.chunked(2).forEach { rowPair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPair.forEach { node ->
                        val idx = nodes.indexOfFirst { it.id == node.id }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pet_node_${node.id}")
                                .clickable { if (idx >= 0) hitNode(idx) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = node.color.copy(alpha = 0.22f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Diamond, contentDescription = null, tint = node.color, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Text("+${node.rewardGems} 💎", style = MaterialTheme.typography.labelMedium, color = BloxBlue, fontWeight = FontWeight.Bold)
                                }
                                Text(node.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                LinearProgressIndicator(
                                    progress = { (node.hp.toFloat() / node.maxHp.toFloat()).coerceIn(0f, 1f) },
                                    color = node.color,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Text("HP ${node.hp}/${node.maxHp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Egg Hatchery Shop
        Text("Toko Telur Pet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { hatchEgg(40, meadowPets) },
                enabled = gems >= 40,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("hatch_meadow_egg")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Telur Rumput\n40 💎", style = MaterialTheme.typography.labelMedium)
            }
            Button(
                onClick = { hatchEgg(120, crystalPets) },
                enabled = gems >= 120,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GrapePurple),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("hatch_crystal_egg")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Telur Kristal\n120 💎", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Owned Pets Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            items(ownedPets) { pet ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = pet.color.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${pet.name} (ATK ${pet.power})",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Kolektor Pet Kristal!",
            subtitle = "Tim pet-mu menghancurkan Permata Raja dengan total ${ownedPets.size} teman hewan!",
            starsEarned = 4,
            unlockedSticker = PandaSticker.PET_MASTER,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetPetsGame() },
            onBackHome = onBack
        )
    }
}
