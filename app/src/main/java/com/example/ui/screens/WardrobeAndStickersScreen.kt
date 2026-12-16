package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.GameSoundEffects
import com.example.data.AccessoryCategory
import com.example.data.AvatarStyle
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.data.PlayerProgress
import com.example.ui.components.PandaAvatarCanvas
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BambooLight
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.BloxBlueSoft
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow

private enum class ShopCategoryFilter(val id: String, val label: String) {
    ALL("all", "Semua"),
    OUTFIT("outfit", "Warna Baju"),
    HAT("hat", "Topi"),
    ACCESSORY("accessory", "Aksesori")
}

private sealed interface PendingShopPurchase {
    data class Outfit(val outfitColor: OutfitColor) : PendingShopPurchase
    data class Accessory(val accessory: PandaAccessory) : PendingShopPurchase
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeAndStickersScreen(
    progress: PlayerProgress,
    onSelectAccessory: (PandaAccessory) -> Unit,
    onSelectOutfitColor: (OutfitColor) -> Unit,
    onSelectAvatarStyle: (AvatarStyle) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val content: @Composable (Modifier) -> Unit = { containerModifier ->
        AvatarCatalogBody(
            progress = progress,
            onSelectAccessory = onSelectAccessory,
            onSelectOutfitColor = onSelectOutfitColor,
            onSelectAvatarStyle = onSelectAvatarStyle,
            modifier = containerModifier
        )
    }

    if (onBack != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.wardrobe_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wardrobe_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    actions = {
                        CoinBalancePill(
                            coins = progress.coins,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            content(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            )
        }
    } else {
        content(Modifier.fillMaxSize())
    }
}

@Composable
fun AvatarCatalogBody(
    progress: PlayerProgress,
    onSelectAccessory: (PandaAccessory) -> Unit,
    onSelectOutfitColor: (OutfitColor) -> Unit,
    onSelectAvatarStyle: (AvatarStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var shopFilter by remember { mutableStateOf(ShopCategoryFilter.ALL) }
    var previewOutfit by remember { mutableStateOf<OutfitColor?>(null) }
    var previewAccessory by remember { mutableStateOf<PandaAccessory?>(null) }
    var pendingPurchase by remember { mutableStateOf<PendingShopPurchase?>(null) }

    val equippedAccessory = PandaAccessory.fromId(progress.equippedAccessory)
    val currentStyle = AvatarStyle.fromId(progress.avatarStyle)
    val equippedOutfit = OutfitColor.fromId(progress.outfitColor)

    val displayOutfit = previewOutfit ?: equippedOutfit
    val displayAccessory = previewAccessory ?: equippedAccessory
    val isPreviewing = previewOutfit != null || previewAccessory != null

    val hatItems = remember { PandaAccessory.entries.filter { it.category == AccessoryCategory.HAT } }
    val accessoryItems = remember { PandaAccessory.entries.filter { it.category == AccessoryCategory.ACCESSORY } }

    fun feedbackTap() {
        GameSoundEffects.playTap()
        if (progress.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Baby Panda Try-On Stage Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(BloxBlueSoft, BambooLight.copy(alpha = 0.78f))
                                )
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPreviewing) HoneyGold else BambooGreen
                                ) {
                                    Text(
                                        text = if (isPreviewing) "Mode Coba" else "Dipakai",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                if (isPreviewing) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier
                                            .clickable {
                                                feedbackTap()
                                                previewOutfit = null
                                                previewAccessory = null
                                            }
                                            .testTag("preview_reset_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset pratinjau", tint = Color(0xFF1E293B), modifier = Modifier.size(16.dp))
                                            Text("Reset", style = MaterialTheme.typography.labelMedium, color = Color(0xFF1E293B))
                                        }
                                    }
                                }
                            }

                            CoinBalancePill(
                                coins = progress.coins,
                                modifier = Modifier.testTag("shop_coin_balance_pill")
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        PandaAvatarCanvas(
                            accessory = displayAccessory,
                            avatarStyle = currentStyle,
                            outfitColor = displayOutfit,
                            modifier = Modifier.size(168.dp)
                        )

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${progress.pandaName} • ${displayAccessory.title}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF18202C)
                        )
                        Text(
                            text = "Baju ${displayOutfit.label} • Ketuk item untuk mencoba!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF3E4C61)
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AvatarStyle.entries.forEach { style ->
                                val isSelected = currentStyle == style
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        feedbackTap()
                                        onSelectAvatarStyle(style)
                                    },
                                    label = { Text("Gaya ${style.label}") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("avatar_style_${style.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Top Tabs: Toko Avatar vs Lencana
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = {
                            feedbackTap()
                            selectedTab = 0
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = {
                            Text("Toko Avatar", style = MaterialTheme.typography.labelLarge)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tab_accessories")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = {
                            feedbackTap()
                            selectedTab = 1
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = {
                            Text(
                                "Lencana (${progress.unlockedStickers.size}/${PandaSticker.entries.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tab_stickers")
                    )
                }
            }

            if (selectedTab == 0) {
                // Shop Category Filter Chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(ShopCategoryFilter.entries, key = { it.id }) { filter ->
                            FilterChip(
                                selected = shopFilter == filter,
                                onClick = {
                                    feedbackTap()
                                    shopFilter = filter
                                },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BloxBlue,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("shop_filter_${filter.id}")
                            )
                        }
                    }
                }

                // Section 1: Warna Baju Bayi Panda
                if (shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.OUTFIT) {
                    item {
                        ShopSectionHeader(
                            title = "Warna Baju Bayi Panda",
                            unlockedCount = progress.unlockedOutfitColors.distinct().size,
                            totalCount = OutfitColor.entries.size
                        )
                    }
                    items(OutfitColor.entries.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowColors.forEach { colorOpt ->
                                val isUnlocked = colorOpt.costCoins == 0L || progress.unlockedOutfitColors.contains(colorOpt.id)
                                val isEquipped = equippedOutfit == colorOpt
                                val isPreviewSelected = previewOutfit == colorOpt
                                OutfitColorShopCard(
                                    outfitColor = colorOpt,
                                    isUnlocked = isUnlocked,
                                    isEquipped = isEquipped,
                                    isPreviewed = isPreviewSelected,
                                    playerCoins = progress.coins,
                                    onCardPreview = {
                                        feedbackTap()
                                        previewOutfit = if (isEquipped) null else colorOpt
                                    },
                                    onActionClick = {
                                        if (isUnlocked) {
                                            feedbackTap()
                                            previewOutfit = null
                                            onSelectOutfitColor(colorOpt)
                                        } else if (progress.coins >= colorOpt.costCoins) {
                                            feedbackTap()
                                            previewOutfit = colorOpt
                                            pendingPurchase = PendingShopPurchase.Outfit(colorOpt)
                                        } else {
                                            GameSoundEffects.playHit()
                                            onSelectOutfitColor(colorOpt)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowColors.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Section 2: Topi Bayi Panda
                if (shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.HAT) {
                    item {
                        ShopSectionHeader(
                            title = "Topi Bayi Panda",
                            unlockedCount = hatItems.count { progress.unlockedAccessories.contains(it.id) },
                            totalCount = hatItems.size
                        )
                    }
                    items(hatItems, key = { it.id }) { item ->
                        AccessoryShopCard(
                            item = item,
                            currentStyle = currentStyle,
                            displayOutfit = displayOutfit,
                            isUnlocked = progress.unlockedAccessories.contains(item.id),
                            isEquipped = equippedAccessory == item,
                            isPreviewed = previewAccessory == item,
                            playerCoins = progress.coins,
                            onPreviewClick = {
                                feedbackTap()
                                previewAccessory = if (equippedAccessory == item) null else item
                            },
                            onActionClick = {
                                val unlocked = progress.unlockedAccessories.contains(item.id)
                                if (unlocked) {
                                    feedbackTap()
                                    previewAccessory = null
                                    onSelectAccessory(item)
                                } else if (progress.coins >= item.costCoins) {
                                    feedbackTap()
                                    previewAccessory = item
                                    pendingPurchase = PendingShopPurchase.Accessory(item)
                                } else {
                                    GameSoundEffects.playHit()
                                    onSelectAccessory(item)
                                }
                            }
                        )
                    }
                }

                // Section 3: Aksesori Bayi Panda
                if (shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.ACCESSORY) {
                    item {
                        ShopSectionHeader(
                            title = "Aksesori Bayi Panda",
                            unlockedCount = accessoryItems.count { progress.unlockedAccessories.contains(it.id) },
                            totalCount = accessoryItems.size
                        )
                    }
                    items(accessoryItems, key = { it.id }) { item ->
                        AccessoryShopCard(
                            item = item,
                            currentStyle = currentStyle,
                            displayOutfit = displayOutfit,
                            isUnlocked = progress.unlockedAccessories.contains(item.id),
                            isEquipped = equippedAccessory == item,
                            isPreviewed = previewAccessory == item,
                            playerCoins = progress.coins,
                            onPreviewClick = {
                                feedbackTap()
                                previewAccessory = if (equippedAccessory == item) null else item
                            },
                            onActionClick = {
                                val unlocked = progress.unlockedAccessories.contains(item.id)
                                if (unlocked) {
                                    feedbackTap()
                                    previewAccessory = null
                                    onSelectAccessory(item)
                                } else if (progress.coins >= item.costCoins) {
                                    feedbackTap()
                                    previewAccessory = item
                                    pendingPurchase = PendingShopPurchase.Accessory(item)
                                } else {
                                    GameSoundEffects.playHit()
                                    onSelectAccessory(item)
                                }
                            }
                        )
                    }
                }
            } else {
                items(PandaSticker.entries, key = { it.id }) { sticker ->
                    val unlocked = progress.unlockedStickers.contains(sticker.id)
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (unlocked) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sticker_card_${sticker.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (unlocked) StarYellow else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                        contentDescription = if (unlocked) "Lencana terbuka" else "Lencana terkunci",
                                        tint = if (unlocked) Color(0xFF4A3100) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sticker.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = sticker.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (unlocked) "Didapat" else "Terkunci",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // Purchase Confirmation Dialog
    val purchase = pendingPurchase
    if (purchase != null) {
        val itemTitle = when (purchase) {
            is PendingShopPurchase.Outfit -> "Baju ${purchase.outfitColor.label}"
            is PendingShopPurchase.Accessory -> purchase.accessory.title
        }
        val itemCategory = when (purchase) {
            is PendingShopPurchase.Outfit -> "Warna Baju"
            is PendingShopPurchase.Accessory -> purchase.accessory.category.label
        }
        val cost = when (purchase) {
            is PendingShopPurchase.Outfit -> purchase.outfitColor.costCoins
            is PendingShopPurchase.Accessory -> purchase.accessory.costCoins
        }
        val dialogOutfit = (purchase as? PendingShopPurchase.Outfit)?.outfitColor ?: displayOutfit
        val dialogAccessory = (purchase as? PendingShopPurchase.Accessory)?.accessory ?: displayAccessory

        AlertDialog(
            onDismissRequest = { pendingPurchase = null },
            title = { Text("Beli Item Avatar?", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PandaAvatarCanvas(
                        accessory = dialogAccessory,
                        avatarStyle = currentStyle,
                        outfitColor = dialogOutfit,
                        modifier = Modifier.size(110.dp)
                    )
                    Text(itemTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "$itemCategory • Harga $cost Koin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Koin: ${progress.coins} → ${(progress.coins - cost).coerceAtLeast(0L)} Koin",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        GameSoundEffects.playUpgrade()
                        when (purchase) {
                            is PendingShopPurchase.Outfit -> {
                                previewOutfit = null
                                onSelectOutfitColor(purchase.outfitColor)
                            }
                            is PendingShopPurchase.Accessory -> {
                                previewAccessory = null
                                onSelectAccessory(purchase.accessory)
                            }
                        }
                        pendingPurchase = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                    modifier = Modifier.testTag("confirm_purchase_button")
                ) {
                    Text("Beli & Pakai", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingPurchase = null },
                    modifier = Modifier.testTag("cancel_purchase_button")
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun CoinBalancePill(
    coins: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFEF3C7),
        border = BorderStroke(1.dp, HoneyGold.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Koin Game",
                tint = HoneyGold,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "$coins Koin",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF78350F)
            )
        }
    }
}

@Composable
private fun ShopSectionHeader(
    title: String,
    unlockedCount: Int,
    totalCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "$unlockedCount/$totalCount Dimiliki",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun OutfitColorShopCard(
    outfitColor: OutfitColor,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isPreviewed: Boolean,
    playerCoins: Long,
    onCardPreview: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canAfford = playerCoins >= outfitColor.costCoins
    val borderColor = when {
        isEquipped -> BambooGreen
        isPreviewed -> HoneyGold
        else -> Color.Transparent
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (borderColor != Color.Transparent) BorderStroke(2.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onCardPreview)
            .testTag("outfit_card_${outfitColor.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(outfitColor.primaryHex), Color(outfitColor.accentHex))
                            )
                        )
                        .border(2.dp, Color.White, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = outfitColor.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isUnlocked) "Dimiliki" else "${outfitColor.costCoins} Koin",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnlocked) BambooGreen else HoneyGold
                    )
                }
            }

            when {
                isEquipped -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BambooGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dipakai", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
                isUnlocked -> {
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("buy_outfit_${outfitColor.id}")
                    ) {
                        Text("Pakai")
                    }
                }
                else -> {
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) HoneyGold else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (canAfford) Color(0xFF4A2C00) else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("buy_outfit_${outfitColor.id}")
                    ) {
                        Icon(
                            imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (canAfford) "Beli ${outfitColor.costCoins}" else "${outfitColor.costCoins} Koin",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessoryShopCard(
    item: PandaAccessory,
    currentStyle: AvatarStyle,
    displayOutfit: OutfitColor,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isPreviewed: Boolean,
    playerCoins: Long,
    onPreviewClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val canAfford = playerCoins >= item.costCoins
    val borderColor = when {
        isEquipped -> BambooGreen
        isPreviewed -> HoneyGold
        else -> Color.Transparent
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (borderColor != Color.Transparent) BorderStroke(2.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreviewClick)
            .testTag("accessory_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                PandaAvatarCanvas(
                    accessory = item,
                    avatarStyle = currentStyle,
                    outfitColor = displayOutfit,
                    isHappyBounce = false,
                    modifier = Modifier.size(58.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                isEquipped -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = BambooGreen
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Sedang dipakai",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Dipakai",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
                isUnlocked -> {
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_accessory_${item.id}")
                    ) {
                        Text("Pakai")
                    }
                }
                else -> {
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) HoneyGold else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (canAfford) Color(0xFF4A2C00) else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_accessory_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("${item.costCoins}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
