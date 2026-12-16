package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaRepository
import com.example.data.PlayerProgress
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.BlockBuilderGameScreen
import com.example.ui.screens.ClinicGameScreen
import com.example.ui.screens.ColoringStudioScreen
import com.example.ui.screens.DisasterSurvivalGameScreen
import com.example.ui.screens.HomeWorldScreen
import com.example.ui.screens.KitchenGameScreen
import com.example.ui.screens.MarketGameScreen
import com.example.ui.screens.ObbyParkourGameScreen
import com.example.ui.screens.PetSimulatorGameScreen
import com.example.ui.screens.RobloxWeb3DGameScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TurboKartGameScreen
import com.example.ui.screens.TycoonFactoryGameScreen
import com.example.ui.screens.WardrobeAndStickersScreen
import com.example.ui.theme.DuniaPandaTheme
import com.example.ui.viewmodel.PandaViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_WARDROBE = "wardrobe"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_BLOX_THREE = "blox_three"
const val ROUTE_OBBY = "obby"
const val ROUTE_TYCOON = "tycoon"
const val ROUTE_DISASTER = "disaster"
const val ROUTE_PETS = "pets"
const val ROUTE_RACING = "racing"
const val ROUTE_SANDBOX = "sandbox"
const val ROUTE_KITCHEN = "kitchen"
const val ROUTE_CLINIC = "clinic"
const val ROUTE_MARKET = "market"
const val ROUTE_COLORING = "coloring"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DuniaPandaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            DuniaPandaApp(currentUserId = user.uid)
        }
    }
}

@Composable
fun DuniaPandaApp(currentUserId: String) {
    val context = LocalContext.current.applicationContext
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val viewModel: PandaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(databaseId)
                PandaViewModel(PandaRepository(db), currentUserId)
            }
        }
    )

    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val recordsState by viewModel.recordsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when (val state = progressState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Menyiapkan 10 Dunia Panda...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Ups! Terjadi kendala memuat data.",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { navController.navigate(ROUTE_HOME) }) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val progress: PlayerProgress = state.data
                val equipped = PandaAccessory.fromId(progress.equippedAccessory)
                val outfitColor = OutfitColor.fromId(progress.outfitColor)
                val recentRecords = (recordsState as? UiState.Success)?.data ?: emptyList()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_HOME) {
                        HomeWorldScreen(
                            progress = progress,
                            recentRecords = recentRecords,
                            onOpenZone = { zone ->
                                val route = when (zone) {
                                    GameZone.BLOX_THREE -> ROUTE_BLOX_THREE
                                    GameZone.OBBY -> ROUTE_OBBY
                                    GameZone.TYCOON -> ROUTE_TYCOON
                                    GameZone.DISASTER -> ROUTE_DISASTER
                                    GameZone.PETS -> ROUTE_PETS
                                    GameZone.RACING -> ROUTE_RACING
                                    GameZone.SANDBOX -> ROUTE_SANDBOX
                                    GameZone.KITCHEN -> ROUTE_KITCHEN
                                    GameZone.CLINIC -> ROUTE_CLINIC
                                    GameZone.MARKET -> ROUTE_MARKET
                                    GameZone.COLORING -> ROUTE_COLORING
                                }
                                navController.navigate(route)
                            },
                            onOpenWardrobe = { navController.navigate(ROUTE_WARDROBE) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onSelectAccessory = { viewModel.unlockOrEquipAccessory(it) },
                            onSelectOutfitColor = { viewModel.buyOrEquipOutfitColor(it) },
                            onSelectAvatarStyle = { viewModel.updateAvatarStyle(it) }
                        )
                    }

                    composable(ROUTE_WARDROBE) {
                        WardrobeAndStickersScreen(
                            progress = progress,
                            onSelectAccessory = { viewModel.unlockOrEquipAccessory(it) },
                            onSelectOutfitColor = { viewModel.buyOrEquipOutfitColor(it) },
                            onSelectAvatarStyle = { viewModel.updateAvatarStyle(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            progress = progress,
                            onSaveSettings = { name, haptics ->
                                viewModel.updateSettings(name, haptics)
                            },
                            onResetProgress = { viewModel.resetProgress() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_BLOX_THREE) {
                        RobloxWeb3DGameScreen(
                            pandaName = progress.pandaName,
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_OBBY) {
                        ObbyParkourGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_TYCOON) {
                        TycoonFactoryGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_DISASTER) {
                        DisasterSurvivalGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PETS) {
                        PetSimulatorGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_RACING) {
                        TurboKartGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_SANDBOX) {
                        BlockBuilderGameScreen(
                            equippedAccessory = equipped,
                            outfitColor = outfitColor,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_KITCHEN) {
                        KitchenGameScreen(
                            equippedAccessory = equipped,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_CLINIC) {
                        ClinicGameScreen(
                            equippedAccessory = equipped,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_MARKET) {
                        MarketGameScreen(
                            equippedAccessory = equipped,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_COLORING) {
                        ColoringStudioScreen(
                            equippedAccessory = equipped,
                            hapticsEnabled = progress.hapticsEnabled,
                            onGameCompleted = { zone, title, stars, sticker ->
                                viewModel.recordMiniGameCompletion(zone, title, stars, sticker)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
