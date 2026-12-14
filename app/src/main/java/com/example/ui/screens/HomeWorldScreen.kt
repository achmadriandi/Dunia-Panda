package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRecord
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PlayerProgress
import com.example.ui.components.PandaAvatarCanvas
import com.example.ui.theme.BambooLight
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.GrapeSoft
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyWarm
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkySoft
import com.example.ui.theme.StarYellow

@Composable
fun HomeWorldScreen(
    progress: PlayerProgress,
    recentRecords: List<GameRecord>,
    onOpenZone: (GameZone) -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val equipped = PandaAccessory.fromId(progress.equippedAccessory)
    val primaryColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Header: Stars Pill + Wardrobe + Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .testTag("stars_counter_pill")
                            .clickable {
                                if (progress.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onOpenWardrobe()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Jumlah bintang",
                                tint = StarYellow,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "${progress.stars} Bintang",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = {
                                    if (progress.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onOpenWardrobe()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_wardrobe_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checkroom,
                                    contentDescription = "Buka Lemari dan Stiker",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Buka Pengaturan",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Poko Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        BambooLight.copy(alpha = 0.55f),
                                        HoneyWarm.copy(alpha = 0.55f)
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White.copy(alpha = 0.85f))
                                .clickable {
                                    if (progress.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onOpenWardrobe()
                                }
                                .testTag("panda_avatar_hero"),
                            contentAlignment = Alignment.Center
                        ) {
                            PandaAvatarCanvas(
                                accessory = equipped,
                                modifier = Modifier.size(108.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.world_hub_greeting, progress.pandaName),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFF1E2920),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.world_hub_prompt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF3E4E42)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.clickable { onOpenWardrobe() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = HoneyGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${progress.unlockedStickers.size}/5 Stiker",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF222B24)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Title
            item {
                Text(
                    text = "Peta Petualangan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 4 Interactive Game Zone Cards
            val zones = listOf(
                ZoneVisualSpec(
                    zone = GameZone.KITCHEN,
                    drawableRes = R.drawable.img_zone_kitchen,
                    badgeColor = BerrySoft,
                    accentColor = BerryCoral,
                    icon = Icons.Rounded.BakeryDining,
                    tag = "Bermain Masak"
                ),
                ZoneVisualSpec(
                    zone = GameZone.CLINIC,
                    drawableRes = R.drawable.img_zone_clinic,
                    badgeColor = BambooLight,
                    accentColor = primaryColor,
                    icon = Icons.Rounded.LocalHospital,
                    tag = "Rawat Hewan"
                ),
                ZoneVisualSpec(
                    zone = GameZone.MARKET,
                    drawableRes = R.drawable.img_zone_market,
                    badgeColor = HoneyWarm,
                    accentColor = HoneyGold,
                    icon = Icons.Rounded.ShoppingBasket,
                    tag = "Hitung & Belanja"
                ),
                ZoneVisualSpec(
                    zone = GameZone.COLORING,
                    drawableRes = null,
                    badgeColor = GrapeSoft,
                    accentColor = GrapePurple,
                    icon = Icons.Rounded.Brush,
                    tag = "Kreativitas"
                )
            )

            if (isWide) {
                items(zones.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        pair.forEach { spec ->
                            ZoneAdventureCard(
                                spec = spec,
                                onClick = {
                                    if (progress.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onOpenZone(spec.zone)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                items(zones, key = { it.zone.id }) { spec ->
                    ZoneAdventureCard(
                        spec = spec,
                        onClick = {
                            if (progress.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onOpenZone(spec.zone)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Recent Medals Strip
            if (recentRecords.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Medali Bermain Terbaru",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentRecords.take(8), key = { it.id.ifEmpty { it.title + it.createdAt } }) { rec ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = StarYellow,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = rec.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "+${rec.starsEarned} Bintang",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ZoneVisualSpec(
    val zone: GameZone,
    val drawableRes: Int?,
    val badgeColor: Color,
    val accentColor: Color,
    val icon: ImageVector,
    val tag: String
)

@Composable
private fun ZoneAdventureCard(
    spec: ZoneVisualSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .testTag("zone_card_${spec.zone.id}")
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
            ) {
                if (spec.drawableRes != null) {
                    Image(
                        painter = painterResource(id = spec.drawableRes),
                        contentDescription = spec.zone.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Rich artistic gradient banner for Studio Warna
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        SkySoft,
                                        GrapeSoft,
                                        BerrySoft
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            listOf(SkyBlue, GrapePurple, BerryCoral, HoneyGold).forEach { dotColor ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = spec.badgeColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = Color(0xFF222B24),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = spec.tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF222B24)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.zone.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = spec.zone.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    shape = CircleShape,
                    color = spec.accentColor,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Mulai ${spec.zone.title}",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
