package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarStyle
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.data.PlayerProgress
import com.example.ui.components.PandaAvatarCanvas
import com.example.ui.theme.BambooLight
import com.example.ui.theme.BloxBlueSoft
import com.example.ui.theme.StarYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeAndStickersScreen(
    progress: PlayerProgress,
    onSelectAccessory: (PandaAccessory) -> Unit,
    onUpdateAppearance: (AvatarStyle, OutfitColor) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val content: @Composable (Modifier) -> Unit = { containerModifier ->
        AvatarCatalogBody(
            progress = progress,
            onSelectAccessory = onSelectAccessory,
            onUpdateAppearance = onUpdateAppearance,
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
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = StarYellow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "${progress.stars}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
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
    onUpdateAppearance: (AvatarStyle, OutfitColor) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val equipped = PandaAccessory.fromId(progress.equippedAccessory)
    val currentStyle = AvatarStyle.fromId(progress.avatarStyle)
    val currentOutfit = OutfitColor.fromId(progress.outfitColor)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live 3D-styled Avatar Stage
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
                                    listOf(BloxBlueSoft, BambooLight.copy(alpha = 0.7f))
                                )
                            )
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PandaAvatarCanvas(
                            accessory = equipped,
                            avatarStyle = currentStyle,
                            outfitColor = currentOutfit,
                            modifier = Modifier.size(172.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${progress.pandaName} • ${equipped.title}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF18202C)
                        )
                        Text(
                            text = equipped.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF3E4C61)
                        )

                        Spacer(Modifier.height(14.dp))

                        // Style Switcher: Blocky 3D vs Classic
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AvatarStyle.entries.forEach { style ->
                                val isSelected = currentStyle == style
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onUpdateAppearance(style, currentOutfit) },
                                    label = { Text("Gaya ${style.label}") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("avatar_style_${style.id}")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Outfit Color Picker
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(OutfitColor.entries, key = { it.id }) { colorOpt ->
                                val selected = colorOpt == currentOutfit
                                Surface(
                                    shape = CircleShape,
                                    color = Color(colorOpt.primaryHex),
                                    modifier = Modifier
                                        .size(if (selected) 44.dp else 38.dp)
                                        .border(
                                            width = if (selected) 3.dp else 1.5.dp,
                                            color = if (selected) Color.White else Color(0x33000000),
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateAppearance(currentStyle, colorOpt) }
                                        .testTag("outfit_color_${colorOpt.id}")
                                ) {
                                    if (selected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = colorOpt.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Filter Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = {
                            Text(
                                "Katalog (${progress.unlockedAccessories.size}/${PandaAccessory.entries.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tab_accessories")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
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
                items(PandaAccessory.entries, key = { it.id }) { item ->
                    val isUnlocked = progress.unlockedAccessories.contains(item.id)
                    val isEquipped = progress.equippedAccessory == item.id
                    val canAfford = progress.stars >= item.costStars

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isEquipped) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    outfitColor = currentOutfit,
                                    isHappyBounce = false,
                                    modifier = Modifier.size(58.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            when {
                                isEquipped -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Sedang dipakai",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Dipakai",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                                isUnlocked -> {
                                    Button(
                                        onClick = { onSelectAccessory(item) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Pakai")
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onSelectAccessory(item) },
                                        enabled = canAfford,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = StarYellow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("${item.costStars}")
                                    }
                                }
                            }
                        }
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
        }
    }
}
