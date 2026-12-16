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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppUpdateChecker
import com.example.data.AvatarStyle
import com.example.data.GameRecord
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.data.PlayerProgress
import com.example.data.ReleaseUpdateInfo
import com.example.data.WorldCategory
import com.example.ui.components.PandaAvatarCanvas
import com.example.ui.components.WorldCoverArtwork
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StarYellow

private enum class HubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PLAZA("Lobi 3D", Icons.Rounded.Public, Icons.Outlined.Home),
    DISCOVER("Jelajah", Icons.Rounded.Explore, Icons.Outlined.Explore),
    AVATAR("Toko", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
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
    onSelectOutfitColor: (OutfitColor) -> Unit,
    onSelectAvatarStyle: (AvatarStyle) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var activeTab by rememberSaveable { mutableStateOf(HubTab.PLAZA) }
    var selectedCategory by rememberSaveable { mutableStateOf(WorldCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var previewZone by remember { mutableStateOf<GameZone?>(null) }
    var availableUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        availableUpdate = AppUpdateChecker.checkForUpdate()
    }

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
                HubTopHeader(
                    coins = progress.coins,
                    stars = progress.stars,
                    onSearchClick = {
                        triggerHaptic()
                        activeTab = HubTab.DISCOVER
                    },
                    onShopClick = {
                        triggerHaptic()
                        activeTab = HubTab.AVATAR
                    },
                    onSettingsClick = {
                        triggerHaptic()
                        onOpenSettings()
                    }
                )

                val updateInfo = availableUpdate
                if (updateInfo != null) {
                    Surface(
                        color = BloxBlue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Update ${updateInfo.latestTag} tersedia!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            Button(
                                onClick = { AppUpdateChecker.openUpdateDownload(context, updateInfo) },
                                colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Unduh", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }

                when (activeTab) {
                    HubTab.PLAZA -> {
                        LobbyPlaza3DBody(
                            progress = progress,
                            onEnterZone = { zone ->
                                triggerHaptic()
                                onOpenZone(zone)
                            },
                            onOpenCatalog = {
                                triggerHaptic()
                                activeTab = HubTab.DISCOVER
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    HubTab.DISCOVER -> {
                        DiscoverWorldsTab(
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            columns = columns,
                            recentRecords = recentRecords,
                            onSearchChange = { searchQuery = it },
                            onSelectCategory = {
                                triggerHaptic()
                                selectedCategory = it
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

                    HubTab.AVATAR -> {
                        AvatarCatalogBody(
                            progress = progress,
                            onSelectAccessory = onSelectAccessory,
                            onSelectOutfitColor = onSelectOutfitColor,
                            onSelectAvatarStyle = onSelectAvatarStyle,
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
                        .height(185.dp)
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
                        Text("Cara Bermain", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(2.dp))
                        Text(zoneToPreview.howToPlay, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("MAIN SEKARANG", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun HubTopHeader(
    coins: Long,
    stars: Long,
    onSearchClick: () -> Unit,
    onShopClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BloxBlue,
                shadowElevation = 3.dp,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text("Dunia Panda 3D", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("11 Dunia • Toko Avatar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Cari Dunia")
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFEF3C7),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .testTag("coins_counter_pill")
                    .clickable(onClick = onShopClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = "Koin Game", tint = HoneyGold, modifier = Modifier.size(18.dp))
                    Text("$coins", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF78350F))
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .testTag("stars_counter_pill")
                    .clickable(onClick = onShopClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = "Jumlah bintang", tint = HoneyGold, modifier = Modifier.size(17.dp))
                    Text("$stars", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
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
private fun DiscoverWorldsTab(
    searchQuery: String,
    selectedCategory: WorldCategory,
    columns: Int,
    recentRecords: List<GameRecord>,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (WorldCategory) -> Unit,
    onPreviewZone: (GameZone) -> Unit,
    onPlayZoneNow: (GameZone) -> Unit
) {
    val featuredZones = remember {
        listOf(GameZone.BLOX_THREE, GameZone.OBBY, GameZone.TYCOON, GameZone.DISASTER, GameZone.PETS, GameZone.RACING, GameZone.SANDBOX)
    }
    val matching = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        GameZone.entries.filter { zone ->
            val catOk = selectedCategory == WorldCategory.ALL || zone.category == selectedCategory
            val qOk = q.isEmpty() ||
                zone.title.lowercase().contains(q) ||
                zone.subtitle.lowercase().contains(q) ||
                zone.category.label.lowercase().contains(q)
            catOk && qOk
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
                placeholder = { Text("Cari game: Obby 3D, Tycoon, Balap, Pet...") },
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

        if (searchQuery.isBlank() && selectedCategory == WorldCategory.ALL) {
            item {
                HeroArenaBannerCard(
                    onLaunchHero = { onPlayZoneNow(GameZone.BLOX_THREE) },
                    onPreviewHero = { onPreviewZone(GameZone.BLOX_THREE) }
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dunia 3D Populer", style = MaterialTheme.typography.titleLarge)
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
        }

        if (recentRecords.isNotEmpty() && searchQuery.isBlank()) {
            val recentZones = recentRecords.map { GameZone.fromId(it.zoneId) }.distinct().take(5)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Lanjutkan Bermain", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentZones, key = { it.id }) { zone ->
                            CompactWorldTile(zone = zone, onClick = { onPreviewZone(zone) }, modifier = Modifier.width(156.dp))
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Semua Dunia (${matching.size})", style = MaterialTheme.typography.titleLarge)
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

        items(matching.chunked(columns)) { rowZones ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowZones.forEach { zone ->
                    CompactWorldTile(zone = zone, onClick = { onPreviewZone(zone) }, modifier = Modifier.weight(1f))
                }
                repeat(columns - rowZones.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroArenaBannerCard(
    onLaunchHero: () -> Unit,
    onPreviewHero: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(198.dp)
            .clickable(onClick = onPreviewHero)
            .testTag("hero_arena_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_arena),
                contentDescription = "Arena Blox Three.js 3D",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x220F172A), Color(0x880F172A), Color(0xEC0F172A))
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElectricCyan,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = "REAL-TIME 3D • OBBY + TYCOON",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF062C38),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Arena Blox 3D",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "Double Jump, Jet Dash, 7 Tahap Obby & Pabrik Tycoon!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onLaunchHero,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("hero_launch_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("MAIN 3D", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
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
            Box(modifier = Modifier.fillMaxWidth().height(142.dp)) {
                WorldCoverArtwork(zone = zone, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0F172A),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(zone.category.label, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StarYellow,
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                ) {
                    Text(zone.rewardPreview, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF3E2800), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(zone.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("👍 ${zone.ratingPercent}%", style = MaterialTheme.typography.labelSmall, color = BambooGreen)
                        Text("👥 ${zone.activePlayersLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Main ${zone.title}", tint = Color.White, modifier = Modifier.size(26.dp))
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
            Box(modifier = Modifier.fillMaxWidth().height(114.dp)) {
                WorldCoverArtwork(zone = zone, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xBB0F172A),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                ) {
                    Text(zone.category.label, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                }
            }
            Column(modifier = Modifier.padding(11.dp)) {
                Text(zone.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("👍 ${zone.ratingPercent}%", style = MaterialTheme.typography.labelSmall, color = BambooGreen)
                    Text(zone.rewardPreview, style = MaterialTheme.typography.labelSmall, color = HoneyGold)
                }
            }
        }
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBadgeBox("${progress.coins}", "Koin", HoneyGold, Modifier.weight(1f))
                        StatBadgeBox("${progress.stars}", "Bintang", BambooGreen, Modifier.weight(1f))
                        StatBadgeBox("${progress.completedGamesCount}", "Main", BloxBlue, Modifier.weight(1f))
                        StatBadgeBox("${progress.unlockedStickers.size}/${PandaSticker.entries.size}", "Lencana", GrapePurple, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onOpenWardrobe, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                            Text("Toko Avatar")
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

        item { Text("Riwayat Kemenangan Terbaru", style = MaterialTheme.typography.titleLarge) }

        if (recentRecords.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Belum ada medali permainan", style = MaterialTheme.typography.titleMedium)
                        Text("Masuki salah satu portal di Lobi 3D untuk bermain!", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onPlayZone(GameZone.OBBY) }) { Text("Main Obby 3D") }
                    }
                }
            }
        } else {
            items(recentRecords.take(12), key = { it.id.ifEmpty { it.title + it.createdAt } }) { rec ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().clickable { onPlayZone(GameZone.fromId(rec.zoneId)) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = StarYellow.copy(alpha = 0.28f), modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = HoneyGold) }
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
    Surface(shape = RoundedCornerShape(16.dp), color = color.copy(alpha = 0.12f), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
