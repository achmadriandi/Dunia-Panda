package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.GameSoundEffects
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PlayerProgress
import com.example.ui.components.Camera3D
import com.example.ui.components.TreeKind3D
import com.example.ui.components.VirtualAnalogJoystick
import com.example.ui.components.drawButterfly3D
import com.example.ui.components.drawFloatingStar3D
import com.example.ui.components.drawFlowerPatch3D
import com.example.ui.components.drawPrism3D
import com.example.ui.components.drawRobloxCharacter3D
import com.example.ui.components.drawTree3D
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.BloxBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.LavaRed
import com.example.ui.theme.StarYellow
import kotlin.math.hypot
import kotlin.math.sin

private data class Portal3D(
    val zone: GameZone,
    val wx: Float,
    val wy: Float,
    val color: Color,
    val shortLabel: String
)

private data class Npc3D(
    val name: String,
    val wx: Float,
    val wy: Float,
    val outfit: OutfitColor,
    val accessory: PandaAccessory,
    val message: String
)

@Composable
fun LobbyPlaza3DBody(
    progress: PlayerProgress,
    onEnterZone: (GameZone) -> Unit,
    onOpenCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val equipped = PandaAccessory.fromId(progress.equippedAccessory)
    val outfitColor = OutfitColor.fromId(progress.outfitColor)

    val portals = remember {
        listOf(
            Portal3D(GameZone.BLOX_THREE, -3.2f, 5.4f, Color(0xFF06B6D4), "Three.js 3D"),
            Portal3D(GameZone.OBBY, -5.0f, -5.0f, Color(0xFFEC4899), "Obby 3D"),
            Portal3D(GameZone.TYCOON, 0f, -5.6f, HoneyGold, "Tycoon Boba"),
            Portal3D(GameZone.DISASTER, 5.0f, -5.0f, LavaRed, "Bencana 3D"),
            Portal3D(GameZone.PETS, -5.4f, 2.8f, ElectricCyan, "Pet Kristal"),
            Portal3D(GameZone.RACING, 5.4f, 2.8f, BloxBlue, "Balap Kart"),
            Portal3D(GameZone.SANDBOX, 0f, 5.6f, GrapePurple, "Bangun 3D")
        )
    }

    val npcs = remember {
        listOf(
            Npc3D(
                "Kapten Blox",
                -2.0f,
                -2.0f,
                OutfitColor.GOLD,
                PandaAccessory.EXPLORER_HAT,
                "Jalan ke portal bercahaya di sekeliling taman luas ini untuk masuk ke dunia 3D!"
            ),
            Npc3D(
                "Koki Poko",
                2.2f,
                -1.4f,
                OutfitColor.CORAL,
                PandaAccessory.CHEF_HAT,
                "Coba kunjungi Dunia Blox Three.js 3D untuk Obby 7 Tahap, Tycoon, dan Hutan Sakura!"
            )
        )
    }

    val plazaCoins = remember {
        listOf(
            Offset(-2.6f, 0.8f),
            Offset(2.6f, 0.8f),
            Offset(0f, 3.0f),
            Offset(-2.2f, -3.6f),
            Offset(2.2f, -3.6f),
            Offset(-5.8f, -1.2f),
            Offset(5.8f, -1.2f),
            Offset(-4.5f, 4.5f),
            Offset(4.5f, 4.5f),
            Offset(0f, -3.2f)
        )
    }
    val collectedCoins = remember { mutableStateListOf<Int>() }

    var playerX by remember { mutableFloatStateOf(0f) }
    var playerY by remember { mutableFloatStateOf(1.2f) }
    var playerZ by remember { mutableFloatStateOf(0f) }
    var velZ by remember { mutableFloatStateOf(0f) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var jumpRequest by remember { mutableStateOf(false) }

    var nearbyPortal by remember { mutableStateOf<Portal3D?>(null) }
    var nearbyNpc by remember { mutableStateOf<Npc3D?>(null) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                animTime += dt

                // Isometric camera-aligned 360 movement
                val vx = (joyX + joyY) * 3.1f
                val vy = (-joyX + joyY) * 3.1f
                val moving = hypot(vx, vy) > 0.15f
                if (moving) {
                    walkPhase += dt * 11f
                    playerX = (playerX + vx * dt).coerceIn(-6.8f, 6.8f)
                    playerY = (playerY + vy * dt).coerceIn(-6.8f, 6.8f)
                }

                // Fountain center collision gentle push
                val distCenter = hypot(playerX, playerY)
                if (distCenter < 1.05f && playerZ < 0.8f && distCenter > 0.01f) {
                    playerX = playerX / distCenter * 1.05f
                    playerY = playerY / distCenter * 1.05f
                }

                // Jump physics
                if (jumpRequest && playerZ <= 0.01f) {
                    velZ = 6.4f
                    jumpRequest = false
                    GameSoundEffects.playJump()
                    if (progress.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    jumpRequest = false
                }
                velZ -= 16f * dt
                playerZ += velZ * dt
                val groundUnder = if (distCenter < 1.05f) 0.9f else 0f
                if (playerZ <= groundUnder) {
                    playerZ = groundUnder
                    velZ = 0f
                }

                // Collect coins
                plazaCoins.forEachIndexed { idx, c ->
                    if (!collectedCoins.contains(idx) && hypot(playerX - c.x, playerY - c.y) < 0.85f) {
                        collectedCoins.add(idx)
                        GameSoundEffects.playCoin()
                        if (progress.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                // Detect nearby portal or NPC
                nearbyPortal = portals.minByOrNull { hypot(playerX - it.wx, playerY - it.wy) }
                    ?.takeIf { hypot(playerX - it.wx, playerY - it.wy) < 1.35f }
                nearbyNpc = npcs.minByOrNull { hypot(playerX - it.wx, playerY - it.wy) }
                    ?.takeIf { hypot(playerX - it.wx, playerY - it.wy) < 1.45f }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0EA5E9), Color(0xFF7DD3FC), Color(0xFFE0F2FE))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileScale = minOf(size.width, size.height) * 0.088f
            val cam = Camera3D(
                camX = playerX,
                camY = playerY,
                camZ = playerZ * 0.35f,
                centerX = size.width * 0.5f,
                centerY = size.height * 0.54f,
                scale = tileScale
            )

            // Draw spacious 15x15 3D Plaza Floor
            for (gx in -7..7) {
                for (gy in -7..7) {
                    val isEdge = gx == -7 || gx == 7 || gy == -7 || gy == 7
                    val isPath = gx == 0 || gy == 0
                    val col = when {
                        isEdge -> Color(0xFF22C55E)
                        isPath -> Color(0xFFE2E8F0)
                        (gx + gy) % 2 == 0 -> Color(0xFF86EFAC)
                        else -> Color(0xFF6EE7B7)
                    }
                    drawPrism3D(
                        cam = cam,
                        x = gx - 0.5f,
                        y = gy - 0.5f,
                        z = -0.45f,
                        w = 0.98f,
                        d = 0.98f,
                        h = 0.45f,
                        topColor = col,
                        hasStuds = !isPath
                    )
                }
            }

            // Depth-sorted 3D Objects in Plaza (Trees, Flowers, Butterflies, Monument, Portals, Coins, NPCs, Player!)
            val drawables = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            // Varied swaying trees framing the park
            val treeSpots = listOf(
                Triple(-6.2f, -6.2f, TreeKind3D.PINE),
                Triple(6.2f, -6.2f, TreeKind3D.SAKURA),
                Triple(-6.2f, 6.2f, TreeKind3D.OAK),
                Triple(6.2f, 6.2f, TreeKind3D.PINE),
                Triple(-6.4f, -1.8f, TreeKind3D.BAMBOO),
                Triple(6.4f, -1.8f, TreeKind3D.SAKURA),
                Triple(-6.4f, 1.5f, TreeKind3D.OAK),
                Triple(6.4f, 1.5f, TreeKind3D.BAMBOO),
                Triple(-2.6f, -6.3f, TreeKind3D.SAKURA),
                Triple(2.6f, -6.3f, TreeKind3D.OAK),
                Triple(-2.6f, 6.3f, TreeKind3D.PINE),
                Triple(2.6f, 6.3f, TreeKind3D.SAKURA)
            )
            treeSpots.forEach { (tx, ty, kind) ->
                drawables.add((tx + ty) to { drawTree3D(cam, tx, ty, 0f, animTime, kind, 1.05f) })
            }

            // Blooming flower patches along paths
            val flowers = listOf(
                Triple(-1.6f, -1.6f, Color(0xFFF43F5E)),
                Triple(1.6f, -1.6f, Color(0xFFFACC15)),
                Triple(-1.6f, 1.6f, Color(0xFFA855F7)),
                Triple(1.6f, 1.6f, Color(0xFF38BDF8)),
                Triple(-3.8f, -1.5f, Color(0xFFFB7185)),
                Triple(3.8f, 1.5f, Color(0xFFFACC15)),
                Triple(-1.5f, 4.0f, Color(0xFFF472B6)),
                Triple(1.5f, -4.0f, Color(0xFF38BDF8))
            )
            flowers.forEach { (fx, fy, fcol) ->
                drawables.add((fx + fy) to { drawFlowerPatch3D(cam, fx, fy, 0f, animTime, fcol) })
            }

            // Fluttering butterflies circling the park
            drawables.add(12f to {
                drawButterfly3D(cam, -2.5f, 2.2f, 1.5f, 1.8f, 1.4f, animTime, Color(0xFFF472B6))
                drawButterfly3D(cam, 2.8f, -2.0f, 1.8f, 2.1f, -1.2f, animTime, Color(0xFF38BDF8))
                drawButterfly3D(cam, 0f, 0f, 2.2f, 2.6f, 0.9f, animTime, Color(0xFFFACC15))
            })

            // Central Golden Monument
            drawables.add(0.1f to {
                drawPrism3D(cam, -0.8f, -0.8f, 0f, 1.6f, 1.6f, 0.35f, Color(0xFFCBD5E1), hasStuds = true)
                drawPrism3D(cam, -0.45f, -0.45f, 0.35f, 0.9f, 0.9f, 0.65f, Color(0xFFF59E0B), glowAlpha = 0.16f)
                drawFloatingStar3D(cam, 0f, 0f, 1.45f, 1.0f, animTime, StarYellow, 0.34f)
            })

            // 6 Glowing 3D Portals
            portals.forEach { p ->
                drawables.add((p.wx + p.wy) to {
                    val pulse = 0.20f + 0.10f * sin(animTime * 4f)
                    // Base pad
                    drawPrism3D(cam, p.wx - 0.7f, p.wy - 0.7f, 0f, 1.4f, 1.4f, 0.14f, p.color, glowAlpha = pulse)
                    // Portal pillars + arch
                    drawPrism3D(cam, p.wx - 0.65f, p.wy - 0.15f, 0.14f, 0.24f, 0.30f, 1.35f, p.color)
                    drawPrism3D(cam, p.wx + 0.41f, p.wy - 0.15f, 0.14f, 0.24f, 0.30f, 1.35f, p.color)
                    drawPrism3D(cam, p.wx - 0.72f, p.wy - 0.18f, 1.49f, 1.44f, 0.36f, 0.26f, p.color)
                    // Swirl ring inside portal
                    val centerPt = cam.project(p.wx, p.wy, 0.85f)
                    drawCircle(p.color.copy(alpha = 0.35f), cam.scale * 0.42f, centerPt)
                    drawCircle(Color.White.copy(alpha = 0.7f), cam.scale * 0.42f, centerPt, style = Stroke(width = 3f))
                })
            }

            // Coins
            plazaCoins.forEachIndexed { idx, c ->
                if (!collectedCoins.contains(idx)) {
                    drawables.add((c.x + c.y) to {
                        drawFloatingStar3D(cam, c.x, c.y, 0.45f, 0f, animTime)
                    })
                }
            }

            // NPCs
            npcs.forEach { npc ->
                drawables.add((npc.wx + npc.wy) to {
                    drawRobloxCharacter3D(
                        cam = cam,
                        wx = npc.wx,
                        wy = npc.wy,
                        wz = 0f,
                        groundZ = 0f,
                        walkPhase = 0f,
                        isMoving = false,
                        outfitColor = npc.outfit,
                        accessory = npc.accessory,
                        animTime = animTime
                    )
                })
            }

            // Player 3D Character
            val isMoving = hypot(joyX, joyY) > 0.1f
            val distC = hypot(playerX, playerY)
            val groundZ = if (distC < 1.05f) 0.9f else 0f
            drawables.add((playerX + playerY + playerZ * 0.01f) to {
                drawRobloxCharacter3D(
                    cam = cam,
                    wx = playerX,
                    wy = playerY,
                    wz = playerZ,
                    groundZ = groundZ,
                    walkPhase = walkPhase,
                    isMoving = isMoving,
                    outfitColor = outfitColor,
                    accessory = equipped,
                    animTime = animTime
                )
            })

            drawables.sortedBy { it.first }.forEach { (_, drawFn) -> drawFn() }
        }

        // Top Floating Plaza Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xCC0F172A)) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text("Kota Lobi 3D", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Koin Taman: ${collectedCoins.size}/${plazaCoins.size}", style = MaterialTheme.typography.labelSmall, color = StarYellow)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                    IconButton(onClick = { GameSoundEffects.toggleMute() }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (GameSoundEffects.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "Suara",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        GameSoundEffects.playCheckpoint()
                        onEnterZone(GameZone.BLOX_THREE)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                    modifier = Modifier.testTag("lobby_open_threejs_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Three.js 3D", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        GameSoundEffects.playTap()
                        onOpenCatalog()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BloxBlue),
                    modifier = Modifier.testTag("lobby_open_catalog_btn")
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("11 Dunia", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Portal / NPC Contextual Bubble
        val portal = nearbyPortal
        val npc = nearbyNpc
        if (portal != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp, start = 20.dp, end = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(portal.zone.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(portal.zone.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            GameSoundEffects.playCheckpoint()
                            onEnterZone(portal.zone)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BambooGreen),
                        modifier = Modifier.testTag("enter_portal_${portal.zone.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("MASUK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (npc != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xF2FFFFFF),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp, start = 20.dp, end = 20.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(npc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BloxBlue)
                    Text(npc.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF1E293B))
                }
            }
        }

        // Bottom 360 Virtual Analog Joystick + Jump Button
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualAnalogJoystick(
                onMove = { x, y ->
                    joyX = x
                    joyY = y
                },
                modifier = Modifier.testTag("lobby_joystick")
            )

            Surface(
                shape = CircleShape,
                color = BambooGreen,
                shadowElevation = 8.dp,
                onClick = { jumpRequest = true },
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .testTag("lobby_jump_btn")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Lompat", tint = Color.White, modifier = Modifier.size(30.dp))
                    Text("LOMPAT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
