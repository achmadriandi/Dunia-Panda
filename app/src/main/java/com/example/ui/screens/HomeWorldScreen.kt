package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AvatarStyle
import com.example.data.GameRecord
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.data.PlayerProgress
import com.example.data.WorldCategory
import com.example.ui.components.PandaAvatarCanvas
import com.example.ui.components.WorldCoverArtwork
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.BloxBlueSoft
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow

private enum class HubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    DISCOVER("Jelajah", Icons.Rounded.Explore, Icons.Outlined.Explore),
    AVATAR("Avatar", Icons.Rounded.Face, Icons.Outlined.Face),
    PROFILE("Profil", Icons.Rounded.Person, Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeWorldScreen(
    progress: PlayerProgress,
    recentRecords: List<GameRecord>,
    onOpenZone: (GameZone) -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectAccessory: (PandaAccessory) -> Unit,
    onUpdateAppearance: (AvatarStyle, OutfitColor) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var activeTab by rememberSaveable { mutableStateOf(HubTab.HOME) }
    var selectedCategory by rememberSaveable { mutableStateOf(WorldCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var previewZone by remember { mutableStateOf<GameZone?>(null) }

    val equipped = PandaAccessory.fromId(progress.equippedAccessory)
    val avatarStyle = AvatarStyle.fromId(progress.avatarStyle)
    val outfitColor = OutfitColor.fromId(progress.outfitColor)

    fun triggerHaptic() {
        if (progress.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp
        val columns = if (maxWidth >= 860.dp) 3 else 2

        val bodyContent: @Composable (Modifier) -> Unit = { contentMod ->
            Column(modifier = contentMod) {
                // Roblox-style persistent top bar
                HubTopHeader(
                    stars = progress.stars,
                    onSearchClick = {
                        triggerHaptic()
                        activeTab = HubTab.DISCOVER
                    },
                    onStarsClick = {
                        triggerHaptic()
                        activeTab = HubTab.AVATAR
                    },
                    onSettingsClick = {
                        triggerHaptic()
                        onOpenSettings()
                    }
                )

                when (activeTab) {
                    HubTab.HOME -> {
                        HomeFeedTab(
                            progress = progress,
                            equipped = equipped,
                            avatarStyle = avatarStyle,
                            outfitColor = outfitColor,
                            recentRecords = recentRecords,
                            selectedCategory = selectedCategory,
                            columns = columns,
                            onSelectCategory = {
                                triggerHaptic()
                                selectedCategory = it
                            },
                            onOpenAvatarTab = {
                                triggerHaptic()
                                activeTab = HubTab.AVATAR
                            },
                            onPreviewZone = { zone ->
                                triggerHaptic()
                                previewZone = zone
                            },
                            onPlayZoneNow = { zone ->
                                triggerHaptic()
                                onOpenZone(zone)
                            }
                        )
                    }

                    HubTab.DISCOVER -> {
                        DiscoverWorldsTab(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            onPreviewZone = { zone ->
                                triggerHaptic()
                                previewZone = zone
                            },
                            onPlayZoneNow = { zone ->
                                triggerHaptic()
                                onOpenZone(zone)
                            }
                        )
                    }

                    HubTab.AVATAR -> {
                        AvatarCatalogBody(
                            progress = progress,
                            onSelectAccessory = onSelectAccessory,
                            onUpdateAppearance = onUpdateAppearance,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    HubTab.PROFILE -> {
                        ProfileOverviewTab(
                            progress = progress,
                            equipped = equipped,
                            avatarStyle = avatarStyle,
                            outfitColor = outfitColor,
                            recentRecords = recentRecords,
                            onOpenWardrobe = onOpenWardrobe,
                            onOpenSettings = onOpenSettings,
                            onPlayZone = onOpenZone
                        )
                    }
                }
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(12.dp))
                    HubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                triggerHaptic()
                                activeTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                bodyContent(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.navigationBars,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        HubTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    triggerHaptic()
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                bodyContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                )
            }
        }
    }

    // Roblox-style Experience Detail Modal Bottom Sheet
    val zoneToPreview = previewZone
    if (zoneToPreview != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { previewZone = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    WorldCoverArtwork(zone = zoneToPreview, modifier = Modifier.fillMaxSize())
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC0F172A),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = zoneToPreview.category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StarYellow,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = zoneToPreview.rewardPreview,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF3E2800),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = zoneToPreview.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, tint = BambooGreen, modifier = Modifier.size(18.dp))
                        Text("${zoneToPreview.ratingPercent}% Disukai", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = BloxBlue, modifier = Modifier.size(18.dp))
                        Text("${zoneToPreview.activePlayersLabel} Aktif", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Text(
                    text = zoneToPreview.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Cara Bermain",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = zoneToPreview.howToPlay,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        previewZone = null
                        onOpenZone(zoneToPreview)
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("launch_world_${zoneToPreview.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "MAIN SEKARANG",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun HubTopHeader(
    stars: Long,
    onSearchClick: () -> Unit,
    onStarsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BloxBlue,
                shadowElevation = 3.dp,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "Dunia Panda",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "10 Dunia Game Seru",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Cari Dunia")
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .testTag("stars_counter_pill")
                    .clickable(onClick = onStarsClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Jumlah bintang",
                        tint = HoneyGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${stars}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Buka Pengaturan")
            }
        }
    }
}

@Composable
private fun HomeFeedTab(
    progress: PlayerProgress,
    equipped: PandaAccessory,
    avatarStyle: AvatarStyle,
    outfitColor: OutfitColor,
    recentRecords: List<GameRecord>,
    selectedCategory: WorldCategory,
    columns: Int,
    onSelectCategory: (WorldCategory) -> Unit,
    onOpenAvatarTab: () -> Unit,
    onPreviewZone: (GameZone) -> Unit,
    onPlayZoneNow: (GameZone) -> Unit
) {
    val featuredZones = remember {
        listOf(GameZone.OBBY, GameZone.TYCOON, GameZone.DISASTER, GameZone.PETS)
    }
    val filteredZones = remember(selectedCategory) {
        if (selectedCategory == WorldCategory.ALL) GameZone.entries
        else GameZone.entries.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Player Hero Banner with Live Blocky Avatar
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(BloxBlueSoft, Color(0xFFD3F9E6))
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable(onClick = onOpenAvatarTab)
                            .testTag("panda_avatar_hero"),
                        contentAlignment = Alignment.Center
                    ) {
                        PandaAvatarCanvas(
                            accessory = equipped,
                            avatarStyle = avatarStyle,
                            outfitColor = outfitColor,
                            modifier = Modifier.size(92.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BloxBlue
                            ) {
                                val level = 1 + (progress.completedGamesCount / 3).toInt()
                                Text(
                                    text = "Lv. $level",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${progress.unlockedStickers.size}/${PandaSticker.entries.size} Lencana",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF334155)
                            )
                        }
                        Text(
                            text = "Hai, ${progress.pandaName}!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier
                                .clickable(onClick = onOpenAvatarTab)
                                .testTag("open_wardrobe_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = BloxBlue, modifier = Modifier.size(16.dp))
                                Text("Ubah Avatar Blox", style = MaterialTheme.typography.labelMedium, color = Color(0xFF0F172A))
                            }
                        }
                    }
                }
            }
        }

        // Featured Roblox-style Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Dunia Unggulan Populer",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(featuredZones, key = { it.id }) { zone ->
                        FeaturedWorldCard(
                            zone = zone,
                            onCardClick = { onPreviewZone(zone) },
                            onQuickPlay = { onPlayZoneNow(zone) }
                        )
                    }
                }
            }
        }

        // Continue Playing strip if user has game history
        if (recentRecords.isNotEmpty()) {
            val recentZones = recentRecords.map { GameZone.fromId(it.zoneId) }.distinct().take(5)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Lanjutkan Bermain",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentZones, key = { it.id }) { zone ->
                            CompactWorldTile(
                                zone = zone,
                                onClick = { onPreviewZone(zone) },
                                modifier = Modifier.width(156.dp)
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Semua Dunia (${filteredZones.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WorldCategory.entries, key = { it.name }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BloxBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Responsive 2-column / 3-column Roblox-style Game Grid
        items(filteredZones.chunked(columns)) { rowZones ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowZones.forEach { zone ->
                    CompactWorldTile(
                        zone = zone,
                        onClick = { onPreviewZone(zone) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowZones.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun FeaturedWorldCard(
    zone: GameZone,
    onCardClick: () -> Unit,
    onQuickPlay: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .width(276.dp)
            .testTag("featured_card_${zone.id}")
            .clickable(onClick = onCardClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                WorldCoverArtwork(zone = zone, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0F172A),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = zone.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StarYellow,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = zone.rewardPreview,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3E2800),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = zone.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "👍 ${zone.ratingPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = BambooGreen
                        )
                        Text(
                            text = "👥 ${zone.activePlayersLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BambooGreen,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onQuickPlay)
                        .testTag("quick_play_${zone.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Main ${zone.title}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWorldTile(
    zone: GameZone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .testTag("zone_card_${zone.id}")
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
            ) {
                WorldCoverArtwork(zone = zone, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xBB0F172A),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = zone.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(11.dp)) {
                Text(
                    text = zone.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👍 ${zone.ratingPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = BambooGreen
                    )
                    Text(
                        text = zone.rewardPreview,
                        style = MaterialTheme.typography.labelSmall,
                        color = HoneyGold
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverWorldsTab(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onPreviewZone: (GameZone) -> Unit,
    onPlayZoneNow: (GameZone) -> Unit
) {
    val matching = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) GameZone.entries
        else GameZone.entries.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.category.label.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari game: Obby, Tycoon, Balap, Pet...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        if (searchQuery.isNotBlank()) {
            item {
                Text(
                    text = "Hasil Pencarian (${matching.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (matching.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Dunia tidak ditemukan", style = MaterialTheme.typography.titleMedium)
                            Text("Coba kata kunci lain seperti Obby, Boba, Pet, atau Kart.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(matching.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { zone ->
                            CompactWorldTile(
                                zone = zone,
                                onClick = { onPreviewZone(zone) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            val sections = listOf(
                "🔥 Paling Sering Dimainkan" to listOf(GameZone.OBBY, GameZone.TYCOON, GameZone.PETS, GameZone.DISASTER),
                "⚡ Aksi Cepat & Tantangan" to listOf(GameZone.RACING, GameZone.DISASTER, GameZone.OBBY),
                "🛠️ Kreasi & Bangun Dunia" to listOf(GameZone.SANDBOX, GameZone.COLORING),
                "🧁 Roleplay & Edukasi Anak" to listOf(GameZone.KITCHEN, GameZone.CLINIC, GameZone.MARKET)
            )
            items(sections) { (header, zones) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = header,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(zones, key = { header + it.id }) { zone ->
                            FeaturedWorldCard(
                                zone = zone,
                                onCardClick = { onPreviewZone(zone) },
                                onQuickPlay = { onPlayZoneNow(zone) }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ProfileOverviewTab(
    progress: PlayerProgress,
    equipped: PandaAccessory,
    avatarStyle: AvatarStyle,
    outfitColor: OutfitColor,
    recentRecords: List<GameRecord>,
    onOpenWardrobe: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayZone: (GameZone) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PandaAvatarCanvas(
                        accessory = equipped,
                        avatarStyle = avatarStyle,
                        outfitColor = outfitColor,
                        modifier = Modifier.size(120.dp)
                    )
                    Text(progress.pandaName, style = MaterialTheme.typography.headlineSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeBox("${progress.stars}", "Bintang", HoneyGold, Modifier.weight(1f))
                        StatBadgeBox("${progress.completedGamesCount}", "Main", BloxBlue, Modifier.weight(1f))
                        StatBadgeBox("${progress.unlockedStickers.size}/${PandaSticker.entries.size}", "Lencana", GrapePurple, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenWardrobe,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lemari & Lencana")
                        }
                        Button(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pengaturan")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Riwayat Kemenangan Terbaru",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (recentRecords.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Belum ada medali permainan", style = MaterialTheme.typography.titleMedium)
                        Text("Mainkan salah satu dari 10 dunia untuk mulai mengoleksi medali!", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onPlayZone(GameZone.OBBY) }) {
                            Text("Coba Obby Pelangi")
                        }
                    }
                }
            }
        } else {
            items(recentRecords.take(12), key = { it.id.ifEmpty { it.title + it.createdAt } }) { rec ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayZone(GameZone.fromId(rec.zoneId)) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StarYellow.copy(alpha = 0.28f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = HoneyGold)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            Text(GameZone.fromId(rec.zoneId).title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("+${rec.starsEarned} ★", style = MaterialTheme.typography.titleSmall, color = BambooGreen)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatBadgeBox(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
