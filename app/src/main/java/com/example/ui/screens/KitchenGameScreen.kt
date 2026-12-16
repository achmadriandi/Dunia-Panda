package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SoupKitchen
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.components.drawStar
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyWarm
import com.example.ui.theme.StarYellow

private enum class KitchenRecipe(val title: String, val baseColor: Color, val frostingColor: Color) {
    STRAWBERRY_CAKE("Kue Stroberi", Color(0xFFFFD8A8), Color(0xFFFF759F)),
    CHOCO_DONUT("Donat Cokelat", Color(0xFFE6B88A), Color(0xFF6B3E26)),
    RAINBOW_CUPCAKE("Cupcake Pelangi", Color(0xFFFFE5B4), Color(0xFF72DDF7))
}

private enum class KitchenStep {
    PICK_RECIPE,
    ADD_INGREDIENTS,
    MIX_BATTER,
    DECORATE
}

private data class IngredientSpec(val id: String, val name: String, val color: Color)

private data class ToppingSpec(val id: String, val name: String, val color: Color)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KitchenGameScreen(
    equippedAccessory: PandaAccessory,
    hapticsEnabled: Boolean,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var step by remember { mutableStateOf(KitchenStep.PICK_RECIPE) }
    var selectedRecipe by remember { mutableStateOf(KitchenRecipe.STRAWBERRY_CAKE) }
    val addedIngredients = remember { mutableStateListOf<String>() }
    var mixCount by remember { mutableIntStateOf(0) }
    val selectedToppings = remember { mutableStateListOf<String>() }
    var showCelebration by remember { mutableStateOf(false) }

    val ingredients = remember {
        listOf(
            IngredientSpec("flour", "Tepung", Color(0xFFFFF3E0)),
            IngredientSpec("egg", "Telur", Color(0xFFFFE082)),
            IngredientSpec("milk", "Susu", Color(0xFFE1F5FE)),
            IngredientSpec("fruit", "Stroberi", Color(0xFFFF8A80))
        )
    }

    val toppings = remember {
        listOf(
            ToppingSpec("cream", "Krim Manis", Color.White),
            ToppingSpec("berry", "Stroberi", Color(0xFFFF4D6D)),
            ToppingSpec("sprinkles", "Meses Warna", Color(0xFF3A86FF)),
            ToppingSpec("star", "Bintang Emas", StarYellow)
        )
    }

    val mixProgress by animateFloatAsState(
        targetValue = (mixCount / 5f).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "mix_progress"
    )

    fun resetGame() {
        step = KitchenStep.PICK_RECIPE
        addedIngredients.clear()
        mixCount = 0
        selectedToppings.clear()
        showCelebration = false
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Dapur Kue Poko",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("kitchen_back_button")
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
                        listOf(BerrySoft.copy(alpha = 0.5f), MaterialTheme.colorScheme.background)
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
                // Step Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val prompt = when (step) {
                        KitchenStep.PICK_RECIPE -> "1. Pilih kue lezat yang ingin kamu buat!"
                        KitchenStep.ADD_INGREDIENTS -> "2. Ketuk semua bahan (${addedIngredients.size}/4) ke dalam mangkuk!"
                        KitchenStep.MIX_BATTER -> "3. Ketuk tombol Aduk (${mixCount}/5) agar adonan lembut!"
                        KitchenStep.DECORATE -> "4. Hias ${selectedRecipe.title} lalu sajikan ke Poko!"
                    }
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                // Visual Stage Canvas
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .padding(16.dp)
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f

                        // Kitchen counter line
                        drawRoundRect(
                            color = Color(0xFFFFE8D6),
                            topLeft = Offset(size.width * 0.08f, size.height * 0.78f),
                            size = Size(size.width * 0.84f, size.height * 0.16f),
                            cornerRadius = CornerRadius(24f, 24f)
                        )

                        if (step == KitchenStep.ADD_INGREDIENTS || step == KitchenStep.MIX_BATTER) {
                            // Mixing Bowl
                            drawArc(
                                color = Color(0xFFFFB703),
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(cx - 130f, cy - 30f),
                                size = Size(260f, 190f)
                            )
                            drawOval(
                                color = Color(0xFFFFD166),
                                topLeft = Offset(cx - 130f, cy - 48f),
                                size = Size(260f, 44f)
                            )
                            // Batter level based on addedIngredients
                            if (addedIngredients.isNotEmpty()) {
                                val fillRatio = addedIngredients.size / 4f
                                drawOval(
                                    color = selectedRecipe.baseColor,
                                    topLeft = Offset(cx - 108f * fillRatio, cy - 38f),
                                    size = Size(216f * fillRatio, 30f)
                                )
                            }
                            // Whisk spinning with mixCount
                            rotate(degrees = (mixCount * 42f), pivot = Offset(cx, cy - 35f)) {
                                drawLine(
                                    color = Color(0xFF8D5524),
                                    start = Offset(cx, cy - 130f),
                                    end = Offset(cx, cy - 35f),
                                    strokeWidth = 14f,
                                    cap = StrokeCap.Round
                                )
                                drawOval(
                                    color = Color(0xFFADB5BD),
                                    topLeft = Offset(cx - 26f, cy - 45f),
                                    size = Size(52f, 45f),
                                    style = Stroke(width = 6f)
                                )
                            }
                        } else {
                            // Draw the Dessert Plate & Cake / Donut / Cupcake
                            drawOval(
                                color = Color(0xFFE9ECEF),
                                topLeft = Offset(cx - 150f, size.height * 0.68f),
                                size = Size(300f, 52f)
                            )
                            when (selectedRecipe) {
                                KitchenRecipe.STRAWBERRY_CAKE -> {
                                    drawRoundRect(
                                        color = selectedRecipe.baseColor,
                                        topLeft = Offset(cx - 105f, cy - 15f),
                                        size = Size(210f, 110f),
                                        cornerRadius = CornerRadius(24f, 24f)
                                    )
                                    drawRoundRect(
                                        color = selectedRecipe.frostingColor,
                                        topLeft = Offset(cx - 110f, cy - 28f),
                                        size = Size(220f, 44f),
                                        cornerRadius = CornerRadius(22f, 22f)
                                    )
                                }
                                KitchenRecipe.CHOCO_DONUT -> {
                                    drawCircle(
                                        color = selectedRecipe.baseColor,
                                        radius = 96f,
                                        center = Offset(cx, cy + 12f)
                                    )
                                    drawCircle(
                                        color = selectedRecipe.frostingColor,
                                        radius = 86f,
                                        center = Offset(cx, cy + 8f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 30f,
                                        center = Offset(cx, cy + 10f)
                                    )
                                }
                                KitchenRecipe.RAINBOW_CUPCAKE -> {
                                    drawRoundRect(
                                        color = Color(0xFFFF8FAB),
                                        topLeft = Offset(cx - 72f, cy + 10f),
                                        size = Size(144f, 82f),
                                        cornerRadius = CornerRadius(18f, 18f)
                                    )
                                    drawCircle(selectedRecipe.frostingColor, 70f, Offset(cx, cy - 8f))
                                    drawCircle(Color(0xFFFFD166), 44f, Offset(cx, cy - 42f))
                                }
                            }

                            // Render selected toppings
                            if (selectedToppings.contains("cream")) {
                                drawCircle(Color.White, 22f, Offset(cx - 48f, cy - 26f))
                                drawCircle(Color.White, 24f, Offset(cx, cy - 34f))
                                drawCircle(Color.White, 22f, Offset(cx + 48f, cy - 26f))
                            }
                            if (selectedToppings.contains("berry")) {
                                drawCircle(Color(0xFFFF2A55), 18f, Offset(cx - 38f, cy - 42f))
                                drawCircle(Color(0xFFFF2A55), 20f, Offset(cx + 36f, cy - 42f))
                            }
                            if (selectedToppings.contains("sprinkles")) {
                                listOf(
                                    Offset(cx - 60f, cy - 12f) to Color(0xFF3A86FF),
                                    Offset(cx - 18f, cy - 18f) to Color(0xFF2FA84F),
                                    Offset(cx + 25f, cy - 14f) to Color(0xFFFFD166),
                                    Offset(cx + 58f, cy - 10f) to Color(0xFF8338EC)
                                ).forEach { (pos, c) ->
                                    drawRoundRect(
                                        color = c,
                                        topLeft = pos,
                                        size = Size(18f, 8f),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                            if (selectedToppings.contains("star")) {
                                drawStar(Offset(cx, cy - 64f), 26f, StarYellow)
                            }
                        }
                    }
                }

                // Controls per Step
                when (step) {
                    KitchenStep.PICK_RECIPE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            KitchenRecipe.entries.forEach { recipe ->
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedRecipe == recipe) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recipe_${recipe.name.lowercase()}")
                                        .clickable {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            GameSoundEffects.playTap()
                                            selectedRecipe = recipe
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = recipe.frostingColor,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (recipe == KitchenRecipe.RAINBOW_CUPCAKE) Icons.Rounded.Icecream else Icons.Rounded.Cake,
                                                    contentDescription = null,
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Text(
                                            text = recipe.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedRecipe == recipe) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    GameSoundEffects.playCheckpoint()
                                    step = KitchenStep.ADD_INGREDIENTS
                                },
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("kitchen_start_cooking")
                            ) {
                                Text("Mulai Memasak!", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    KitchenStep.ADD_INGREDIENTS -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ingredients.forEach { ing ->
                                val isAdded = addedIngredients.contains(ing.id)
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isAdded) MaterialTheme.colorScheme.primaryContainer else ing.color,
                                    shadowElevation = if (isAdded) 0.dp else 3.dp,
                                    modifier = Modifier
                                        .size(width = 138.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .testTag("ingredient_${ing.id}")
                                        .clickable(enabled = !isAdded) {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            addedIngredients.add(ing.id)
                                            GameSoundEffects.playCoin()
                                            if (addedIngredients.size == ingredients.size) {
                                                GameSoundEffects.playUpgrade()
                                                step = KitchenStep.MIX_BATTER
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = when (ing.id) {
                                                "egg" -> Icons.Rounded.Egg
                                                "milk" -> Icons.Rounded.LocalDrink
                                                else -> Icons.Rounded.Restaurant
                                            },
                                            contentDescription = null,
                                            tint = Color(0xFF222B24)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isAdded) "${ing.name} ✓" else ing.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color(0xFF222B24)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KitchenStep.MIX_BATTER -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { mixProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                color = HoneyGold,
                                trackColor = HoneyWarm
                            )

                            Button(
                                onClick = {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (mixCount < 5) {
                                        mixCount += 1
                                        GameSoundEffects.playBounce()
                                    }
                                    if (mixCount >= 5) {
                                        GameSoundEffects.playUpgrade()
                                        step = KitchenStep.DECORATE
                                    }
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HoneyGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .testTag("kitchen_mix_button")
                            ) {
                                Icon(Icons.Rounded.SoupKitchen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Aduk Adonan! ($mixCount/5)", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    KitchenStep.DECORATE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                toppings.forEach { top ->
                                    val selected = selectedToppings.contains(top.id)
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .testTag("topping_${top.id}")
                                            .clickable {
                                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                GameSoundEffects.playTap()
                                                if (selected) selectedToppings.remove(top.id) else selectedToppings.add(top.id)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(top.color)
                                            )
                                            Text(top.name, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    GameSoundEffects.playVictory()
                                    onGameCompleted(
                                        GameZone.KITCHEN,
                                        selectedRecipe.title,
                                        3L,
                                        PandaSticker.CHEF_STAR
                                    )
                                    showCelebration = true
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BerryCoral),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("kitchen_serve_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Sajikan ke Poko!", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCelebration) {
        CelebrationOverlay(
            title = "Yummy! Lezat Sekali!",
            subtitle = "Poko sangat menyukai ${selectedRecipe.title} buatanmu!",
            starsEarned = 3,
            unlockedSticker = PandaSticker.CHEF_STAR,
            equippedAccessory = equippedAccessory,
            onPlayAgain = { resetGame() },
            onBackHome = {
                showCelebration = false
                onBack()
            }
        )
    }
}
