package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 3D Isometric/Axonometric Camera & Projection Helper for Roblox-style 3D worlds.
 * Coordinates:
 *   x = East/West, y = North/South (depth), z = Up/Down altitude.
 */
data class Camera3D(
    val camX: Float,
    val camY: Float,
    val camZ: Float = 0f,
    val centerX: Float,
    val centerY: Float,
    val scale: Float
) {
    fun project(wx: Float, wy: Float, wz: Float): Offset {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        val sx = centerX + (dx - dy) * 0.866f * scale
        val sy = centerY + (dx + dy) * 0.44f * scale - dz * 0.96f * scale
        return Offset(sx, sy)
    }
}

sealed interface Renderable3D {
    val sortDepth: Float
    fun DrawScope.draw(cam: Camera3D, animTime: Float)
}

data class Box3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val h: Float,
    val topColor: Color,
    val leftColor: Color = topColor.darken(0.18f),
    val rightColor: Color = topColor.darken(0.32f),
    val hasStuds: Boolean = false,
    val glowAlpha: Float = 0f
) : Renderable3D {
    override val sortDepth: Float
        get() = (x + w * 0.5f) + (y + d * 0.5f) + z * 0.01f

    override fun DrawScope.draw(cam: Camera3D, animTime: Float) {
        drawPrism3D(cam, x, y, z, w, d, h, topColor, leftColor, rightColor, hasStuds, glowAlpha)
    }
}

fun DrawScope.drawPrism3D(
    cam: Camera3D,
    x: Float,
    y: Float,
    z: Float,
    w: Float,
    d: Float,
    h: Float,
    topColor: Color,
    leftColor: Color = topColor.darken(0.18f),
    rightColor: Color = topColor.darken(0.32f),
    hasStuds: Boolean = false,
    glowAlpha: Float = 0f
) {
    // 8 corners projected
    val t00 = cam.project(x, y, z + h)
    val t10 = cam.project(x + w, y, z + h)
    val t11 = cam.project(x + w, y + d, z + h)
    val t01 = cam.project(x, y + d, z + h)

    val b10 = cam.project(x + w, y, z)
    val b11 = cam.project(x + w, y + d, z)
    val b01 = cam.project(x, y + d, z)

    if (glowAlpha > 0f) {
        val c = cam.project(x + w * 0.5f, y + d * 0.5f, z + h * 0.5f)
        drawCircle(topColor.copy(alpha = glowAlpha), radius = cam.scale * maxOf(w, d) * 0.72f, center = c)
    }

    // Left visible face (y + d front-left)
    val leftFace = Path().apply {
        moveTo(t01.x, t01.y)
        lineTo(t11.x, t11.y)
        lineTo(b11.x, b11.y)
        lineTo(b01.x, b01.y)
        close()
    }
    drawPath(leftFace, leftColor)

    // Right visible face (x + w front-right)
    val rightFace = Path().apply {
        moveTo(t10.x, t10.y)
        lineTo(t11.x, t11.y)
        lineTo(b11.x, b11.y)
        lineTo(b10.x, b10.y)
        close()
    }
    drawPath(rightFace, rightColor)

    // Top face
    val topFace = Path().apply {
        moveTo(t00.x, t00.y)
        lineTo(t10.x, t10.y)
        lineTo(t11.x, t11.y)
        lineTo(t01.x, t01.y)
        close()
    }
    drawPath(topFace, topColor)
    drawPath(topFace, Color.White.copy(alpha = 0.22f), style = Stroke(width = 1.6f))

    // Optional Roblox/toy-block top studs
    if (hasStuds && w >= 0.7f && d >= 0.7f) {
        val studCol = topColor.lighten(0.14f)
        val studPts = listOf(
            cam.project(x + w * 0.28f, y + d * 0.28f, z + h + 0.04f),
            cam.project(x + w * 0.72f, y + d * 0.28f, z + h + 0.04f),
            cam.project(x + w * 0.28f, y + d * 0.72f, z + h + 0.04f),
            cam.project(x + w * 0.72f, y + d * 0.72f, z + h + 0.04f)
        )
        studPts.forEach { pt ->
            drawOval(
                color = studCol,
                topLeft = Offset(pt.x - cam.scale * 0.11f, pt.y - cam.scale * 0.06f),
                size = androidx.compose.ui.geometry.Size(cam.scale * 0.22f, cam.scale * 0.12f)
            )
        }
    }
}

/**
 * Articulated 3D Roblox-Style Blocky Panda Character rendered with shaded 3D limbs,
 * torso, blocky panda head, ground shadow, walk cycle, and 3D accessory!
 */
fun DrawScope.drawRobloxCharacter3D(
    cam: Camera3D,
    wx: Float,
    wy: Float,
    wz: Float,
    groundZ: Float,
    walkPhase: Float,
    isMoving: Boolean,
    outfitColor: OutfitColor,
    accessory: PandaAccessory,
    animTime: Float,
    scaleFactor: Float = 1f
) {
    // 1. Ground shadow directly below character
    val shadowCenter = cam.project(wx, wy, groundZ + 0.02f)
    val heightAbove = (wz - groundZ).coerceAtLeast(0f)
    val shadowScale = (1f - heightAbove * 0.14f).coerceIn(0.38f, 1f) * scaleFactor
    drawOval(
        color = Color(0x45000000),
        topLeft = Offset(shadowCenter.x - cam.scale * 0.42f * shadowScale, shadowCenter.y - cam.scale * 0.22f * shadowScale),
        size = androidx.compose.ui.geometry.Size(cam.scale * 0.84f * shadowScale, cam.scale * 0.44f * shadowScale)
    )

    val s = scaleFactor
    val swing = if (isMoving) sin(walkPhase) * 0.18f else 0f
    val bob = if (isMoving) kotlin.math.abs(sin(walkPhase)) * 0.06f else sin(animTime * 2.5f) * 0.02f
    val baseZ = wz + bob

    val darkFur = Color(0xFF1E293B)
    val jacket = Color(outfitColor.primaryHex)
    val jacketTrim = Color(outfitColor.accentHex)

    // 2. Left & Right 3D Legs
    drawPrism3D(cam, wx - 0.22f * s, wy - 0.10f * s + swing, baseZ, 0.18f * s, 0.20f * s, 0.42f * s, darkFur)
    drawPrism3D(cam, wx + 0.04f * s, wy - 0.10f * s - swing, baseZ, 0.18f * s, 0.20f * s, 0.42f * s, darkFur)

    // 3. 3D Blocky Torso
    drawPrism3D(cam, wx - 0.28f * s, wy - 0.16f * s, baseZ + 0.42f * s, 0.56f * s, 0.32f * s, 0.56f * s, jacket)
    // Torso badge
    val chest = cam.project(wx, wy + 0.17f * s, baseZ + 0.72f * s)
    drawCircle(jacketTrim, radius = cam.scale * 0.10f * s, center = chest)

    // 4. Swinging 3D Arms
    drawPrism3D(cam, wx - 0.46f * s, wy - 0.10f * s - swing, baseZ + 0.46f * s, 0.16f * s, 0.20f * s, 0.50f * s, darkFur)
    drawPrism3D(cam, wx + 0.30f * s, wy - 0.10f * s + swing, baseZ + 0.46f * s, 0.16f * s, 0.20f * s, 0.50f * s, darkFur)

    // 5. 3D Blocky Panda Head
    val headZ = baseZ + 0.98f * s
    drawPrism3D(
        cam = cam,
        x = wx - 0.30f * s,
        y = wy - 0.24f * s,
        z = headZ,
        w = 0.60f * s,
        d = 0.48f * s,
        h = 0.52f * s,
        topColor = Color(0xFFFFFEFA),
        leftColor = Color(0xFFF1F5F9),
        rightColor = Color(0xFFE2E8F0)
    )
    // 3D Panda Ears
    drawPrism3D(cam, wx - 0.34f * s, wy - 0.12f * s, headZ + 0.48f * s, 0.18f * s, 0.18f * s, 0.18f * s, darkFur)
    drawPrism3D(cam, wx + 0.16f * s, wy - 0.12f * s, headZ + 0.48f * s, 0.18f * s, 0.18f * s, 0.18f * s, darkFur)

    // Face features projected onto front of 3D head
    val leftEye = cam.project(wx - 0.12f * s, wy + 0.25f * s, headZ + 0.30f * s)
    val rightEye = cam.project(wx + 0.12f * s, wy + 0.25f * s, headZ + 0.30f * s)
    val nose = cam.project(wx, wy + 0.25f * s, headZ + 0.18f * s)
    drawCircle(darkFur, cam.scale * 0.085f * s, leftEye)
    drawCircle(darkFur, cam.scale * 0.085f * s, rightEye)
    drawCircle(Color.White, cam.scale * 0.032f * s, leftEye)
    drawCircle(Color.White, cam.scale * 0.032f * s, rightEye)
    drawCircle(darkFur, cam.scale * 0.045f * s, nose)

    // 6. 3D Accessory on top of head
    when (accessory) {
        PandaAccessory.NONE -> Unit
        PandaAccessory.CROWN -> {
            drawPrism3D(cam, wx - 0.20f * s, wy - 0.14f * s, headZ + 0.52f * s, 0.40f * s, 0.28f * s, 0.20f * s, Color(0xFFFFD166))
        }
        PandaAccessory.CHEF_HAT -> {
            drawPrism3D(cam, wx - 0.22f * s, wy - 0.16f * s, headZ + 0.52f * s, 0.44f * s, 0.32f * s, 0.34f * s, Color.White)
        }
        PandaAccessory.PANDA_BEANIE -> {
            drawPrism3D(cam, wx - 0.26f * s, wy - 0.20f * s, headZ + 0.50f * s, 0.52f * s, 0.40f * s, 0.22f * s, Color(0xFF22C55E))
            drawPrism3D(cam, wx - 0.08f * s, wy - 0.06f * s, headZ + 0.72f * s, 0.16f * s, 0.12f * s, 0.14f * s, Color(0xFF86EFAC))
        }
        PandaAccessory.BELL_COLLAR -> {
            drawPrism3D(cam, wx - 0.30f * s, wy - 0.18f * s, baseZ + 0.92f * s, 0.60f * s, 0.36f * s, 0.09f * s, Color(0xFFF43F5E))
            val bellPos = cam.project(wx, wy + 0.20f * s, baseZ + 0.88f * s)
            drawCircle(Color(0xFFFFD166), cam.scale * 0.10f * s, bellPos)
        }
        PandaAccessory.EXPLORER_HAT -> {
            drawPrism3D(cam, wx - 0.34f * s, wy - 0.26f * s, headZ + 0.50f * s, 0.68f * s, 0.52f * s, 0.08f * s, Color(0xFFD4A373))
            drawPrism3D(cam, wx - 0.20f * s, wy - 0.16f * s, headZ + 0.58f * s, 0.40f * s, 0.32f * s, 0.22f * s, Color(0xFFBC8A5F))
        }
        PandaAccessory.WIZARD_HAT -> {
            drawPrism3D(cam, wx - 0.32f * s, wy - 0.24f * s, headZ + 0.50f * s, 0.64f * s, 0.48f * s, 0.08f * s, Color(0xFF7C3AED))
            drawPrism3D(cam, wx - 0.16f * s, wy - 0.12f * s, headZ + 0.58f * s, 0.32f * s, 0.24f * s, 0.34f * s, Color(0xFF5B21B6))
        }
        PandaAccessory.NINJA_BAND -> {
            drawPrism3D(cam, wx - 0.31f * s, wy - 0.25f * s, headZ + 0.36f * s, 0.62f * s, 0.50f * s, 0.10f * s, Color(0xFFEF4444))
        }
        PandaAccessory.CYBER_VISOR, PandaAccessory.STAR_GLASSES -> {
            val visorCol = if (accessory == PandaAccessory.CYBER_VISOR) Color(0xFF06B6D4) else Color(0xFFFFD166)
            drawPrism3D(cam, wx - 0.24f * s, wy + 0.20f * s, headZ + 0.24f * s, 0.48f * s, 0.10f * s, 0.14f * s, visorCol)
        }
        PandaAccessory.ASTRONAUT -> {
            val helm = cam.project(wx, wy, headZ + 0.28f * s)
            drawCircle(Color(0x3838BDF8), cam.scale * 0.48f * s, helm)
            drawCircle(Color(0xFF38BDF8), cam.scale * 0.48f * s, helm, style = Stroke(width = 3f))
        }
        PandaAccessory.ANGEL_HALO -> {
            val halo = cam.project(wx, wy, headZ + 0.72f * s)
            drawOval(
                color = Color(0xFFFFD166),
                topLeft = Offset(halo.x - cam.scale * 0.26f * s, halo.y - cam.scale * 0.10f * s),
                size = androidx.compose.ui.geometry.Size(cam.scale * 0.52f * s, cam.scale * 0.20f * s),
                style = Stroke(width = 4f)
            )
        }
        PandaAccessory.GAMER_HEADSET -> {
            drawPrism3D(cam, wx - 0.36f * s, wy - 0.08f * s, headZ + 0.16f * s, 0.08f * s, 0.18f * s, 0.24f * s, Color(0xFF06B6D4))
            drawPrism3D(cam, wx + 0.28f * s, wy - 0.08f * s, headZ + 0.16f * s, 0.08f * s, 0.18f * s, 0.24f * s, Color(0xFF06B6D4))
        }
        PandaAccessory.RAINBOW_BOW -> {
            drawPrism3D(cam, wx + 0.12f * s, wy - 0.10f * s, headZ + 0.54f * s, 0.24f * s, 0.16f * s, 0.14f * s, Color(0xFFFF5D8F))
        }
    }
}

/**
 * 3D Spinning Star / Coin with ground shadow.
 */
fun DrawScope.drawFloatingStar3D(
    cam: Camera3D,
    wx: Float,
    wy: Float,
    wz: Float,
    groundZ: Float,
    animTime: Float,
    color: Color = Color(0xFFFFD166),
    radiusScale: Float = 0.26f
) {
    val shadow = cam.project(wx, wy, groundZ + 0.02f)
    drawOval(
        color = Color(0x33000000),
        topLeft = Offset(shadow.x - cam.scale * 0.18f, shadow.y - cam.scale * 0.09f),
        size = androidx.compose.ui.geometry.Size(cam.scale * 0.36f, cam.scale * 0.18f)
    )
    val bob = sin(animTime * 4.2f + wx + wy) * 0.12f
    val pt = cam.project(wx, wy, wz + bob)
    drawCircle(color.copy(alpha = 0.28f), cam.scale * radiusScale * 1.45f, pt)
    drawStar(pt, cam.scale * radiusScale, color)
}

enum class TreeKind3D { OAK, PINE, SAKURA, BAMBOO }

/**
 * 3D Blocky Tree with lush styles (Oak, Pine, Sakura, Bamboo) and gentle wind-sway animation.
 */
fun DrawScope.drawTree3D(
    cam: Camera3D,
    wx: Float,
    wy: Float,
    wz: Float,
    animTime: Float = 0f,
    kind: TreeKind3D = TreeKind3D.OAK,
    scale: Float = 1f
) {
    val sway = sin(animTime * 2.1f + wx * 0.9f + wy * 0.7f) * 0.055f * scale
    // Ground shadow under tree
    val sh = cam.project(wx, wy, wz + 0.02f)
    drawOval(
        color = Color(0x30000000),
        topLeft = Offset(sh.x - cam.scale * 0.56f * scale, sh.y - cam.scale * 0.28f * scale),
        size = androidx.compose.ui.geometry.Size(cam.scale * 1.12f * scale, cam.scale * 0.56f * scale)
    )

    when (kind) {
        TreeKind3D.OAK -> {
            drawPrism3D(cam, wx - 0.16f * scale, wy - 0.16f * scale, wz, 0.32f * scale, 0.32f * scale, 0.90f * scale, Color(0xFF92400E))
            drawPrism3D(cam, wx - 0.58f * scale + sway, wy - 0.58f * scale, wz + 0.88f * scale, 1.16f * scale, 1.16f * scale, 0.74f * scale, Color(0xFF22C55E), hasStuds = true)
            drawPrism3D(cam, wx - 0.38f * scale + sway * 1.4f, wy - 0.38f * scale, wz + 1.60f * scale, 0.76f * scale, 0.76f * scale, 0.54f * scale, Color(0xFF4ADE80), hasStuds = true)
        }
        TreeKind3D.PINE -> {
            drawPrism3D(cam, wx - 0.14f * scale, wy - 0.14f * scale, wz, 0.28f * scale, 0.28f * scale, 0.75f * scale, Color(0xFF78350F))
            drawPrism3D(cam, wx - 0.62f * scale + sway * 0.6f, wy - 0.62f * scale, wz + 0.72f * scale, 1.24f * scale, 1.24f * scale, 0.54f * scale, Color(0xFF15803D), hasStuds = true)
            drawPrism3D(cam, wx - 0.45f * scale + sway * 1.1f, wy - 0.45f * scale, wz + 1.26f * scale, 0.90f * scale, 0.90f * scale, 0.50f * scale, Color(0xFF16A34A), hasStuds = true)
            drawPrism3D(cam, wx - 0.28f * scale + sway * 1.6f, wy - 0.28f * scale, wz + 1.76f * scale, 0.56f * scale, 0.56f * scale, 0.46f * scale, Color(0xFF22C55E), hasStuds = true)
        }
        TreeKind3D.SAKURA -> {
            drawPrism3D(cam, wx - 0.15f * scale, wy - 0.15f * scale, wz, 0.30f * scale, 0.30f * scale, 0.88f * scale, Color(0xFF7C2D12))
            drawPrism3D(cam, wx - 0.60f * scale + sway, wy - 0.60f * scale, wz + 0.86f * scale, 1.20f * scale, 1.20f * scale, 0.68f * scale, Color(0xFFF472B6), hasStuds = true, glowAlpha = 0.10f)
            drawPrism3D(cam, wx - 0.38f * scale + sway * 1.4f, wy - 0.38f * scale, wz + 1.52f * scale, 0.76f * scale, 0.76f * scale, 0.48f * scale, Color(0xFFFBCFE8), hasStuds = true)
        }
        TreeKind3D.BAMBOO -> {
            val offsets = listOf(Offset(-0.20f, -0.14f), Offset(0.18f, 0.10f), Offset(-0.04f, 0.22f))
            offsets.forEachIndexed { idx, off ->
                val h = (1.5f + idx * 0.35f) * scale
                drawPrism3D(cam, wx + off.x * scale + sway * (idx + 1) * 0.5f, wy + off.y * scale, wz, 0.16f * scale, 0.16f * scale, h, if (idx % 2 == 0) Color(0xFF22C55E) else Color(0xFF4ADE80))
                drawPrism3D(cam, wx + (off.x - 0.10f) * scale + sway * (idx + 1) * 0.7f, wy + (off.y - 0.10f) * scale, wz + h, 0.36f * scale, 0.36f * scale, 0.24f * scale, Color(0xFF86EFAC))
            }
        }
    }
}

/**
 * Animated blooming flower patch on grass tiles.
 */
fun DrawScope.drawFlowerPatch3D(
    cam: Camera3D,
    wx: Float,
    wy: Float,
    wz: Float,
    animTime: Float,
    petalColor: Color
) {
    val bob = sin(animTime * 3.0f + wx * 2f + wy) * 0.03f
    val stem = cam.project(wx, wy, wz + 0.14f + bob)
    drawCircle(Color(0xFF16A34A), cam.scale * 0.14f, cam.project(wx, wy, wz + 0.03f))
    drawCircle(petalColor, cam.scale * 0.11f, stem)
    drawCircle(Color(0xFFFEF08A), cam.scale * 0.05f, stem)
}

/**
 * Fluttering butterfly / bird orbiting playfully in 3D space.
 */
fun DrawScope.drawButterfly3D(
    cam: Camera3D,
    centerX: Float,
    centerY: Float,
    baseZ: Float,
    radius: Float,
    speed: Float,
    animTime: Float,
    color: Color
) {
    val angle = animTime * speed + centerX
    val bx = centerX + cos(angle) * radius
    val by = centerY + sin(angle) * radius
    val bz = baseZ + sin(animTime * 4.5f + centerY) * 0.25f
    val pt = cam.project(bx, by, bz)
    val flap = kotlin.math.abs(sin(animTime * 15f)) * 0.09f + 0.04f
    drawOval(
        color = color,
        topLeft = Offset(pt.x - cam.scale * flap, pt.y - cam.scale * 0.07f),
        size = androidx.compose.ui.geometry.Size(cam.scale * flap * 2f, cam.scale * 0.14f)
    )
    drawCircle(Color(0xFF0F172A), cam.scale * 0.03f, pt)
}

/**
 * Smooth 360-degree Virtual Analog Joystick (Roblox mobile style) supporting multi-touch!
 */
@Composable
fun VirtualAnalogJoystick(
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 132.dp
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .pointerInput(Unit) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxDist = size.width * 0.34f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    fun updateFrom(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxDist && dist > 0f) {
                            Offset(delta.x / dist * maxDist, delta.y / dist * maxDist)
                        } else {
                            delta
                        }
                        knobOffset = clamped
                        val nx = (clamped.x / maxDist).coerceIn(-1f, 1f)
                        val ny = (clamped.y / maxDist).coerceIn(-1f, 1f)
                        onMove(nx, ny)
                    }
                    updateFrom(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        updateFrom(change.position)
                        change.consume()
                    }
                    active = false
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.45f
            drawCircle(
                color = if (active) Color(0x550F172A) else Color(0x380F172A),
                radius = outerR,
                center = c
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = outerR,
                center = c,
                style = Stroke(width = 4f)
            )
            // Crosshair direction hints
            drawLine(Color.White.copy(alpha = 0.25f), Offset(c.x - outerR * 0.6f, c.y), Offset(c.x + outerR * 0.6f, c.y), strokeWidth = 2f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.25f), Offset(c.x, c.y - outerR * 0.6f), Offset(c.x, c.y + outerR * 0.6f), strokeWidth = 2f, cap = StrokeCap.Round)

            // Thumb knob
            val knobPos = c + knobOffset
            drawCircle(Color(0x44000000), size.minDimension * 0.19f, knobPos + Offset(0f, 4f))
            drawCircle(
                color = if (active) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.92f),
                radius = size.minDimension * 0.19f,
                center = knobPos
            )
            drawCircle(
                color = Color(0xFF1E293B),
                radius = size.minDimension * 0.19f,
                center = knobPos,
                style = Stroke(width = 3f)
            )
        }
    }
}

fun Color.darken(factor: Float): Color {
    val f = (1f - factor).coerceIn(0f, 1f)
    return Color(red * f, green * f, blue * f, alpha)
}

fun Color.lighten(factor: Float): Color {
    val f = factor.coerceIn(0f, 1f)
    return Color(
        red + (1f - red) * f,
        green + (1f - green) * f,
        blue + (1f - blue) * f,
        alpha
    )
}

data class Particle3D(
    var wx: Float,
    var wy: Float,
    var wz: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val size: Float = 0.16f
)

fun MutableList<Particle3D>.spawnBurst3D(
    wx: Float,
    wy: Float,
    wz: Float,
    colors: List<Color>,
    count: Int = 10,
    speed: Float = 3.2f
) {
    for (i in 0 until count) {
        val angle = (i.toFloat() / count.coerceAtLeast(1)) * 6.283f + (i % 3) * 0.35f
        val horiz = speed * (0.45f + ((i * 37) % 10) * 0.06f)
        add(
            Particle3D(
                wx = wx,
                wy = wy,
                wz = wz,
                vx = cos(angle) * horiz,
                vy = sin(angle) * horiz,
                vz = 2.0f + ((i * 19) % 10) * 0.32f,
                life = 0.55f,
                maxLife = 0.55f,
                color = colors[i % colors.size],
                size = 0.14f + (i % 3) * 0.04f
            )
        )
    }
    if (size > 90) {
        subList(0, size - 90).clear()
    }
}

fun MutableList<Particle3D>.spawnBurst3D(
    wx: Float,
    wy: Float,
    wz: Float,
    color: Color,
    count: Int = 10,
    speed: Float = 3.2f
) = spawnBurst3D(wx, wy, wz, listOf(color, Color.White), count, speed)

fun MutableList<Particle3D>.step3D(dt: Float) {
    val iter = listIterator()
    while (iter.hasNext()) {
        val p = iter.next()
        p.life -= dt
        if (p.life <= 0f) {
            iter.remove()
        } else {
            p.vz -= 9.5f * dt
            p.wx += p.vx * dt
            p.wy += p.vy * dt
            p.wz = (p.wz + p.vz * dt).coerceAtLeast(0.05f)
        }
    }
}

fun DrawScope.drawParticles3D(cam: Camera3D, particles: List<Particle3D>) {
    particles.forEach { p ->
        val pt = cam.project(p.wx, p.wy, p.wz)
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val r = (cam.scale * p.size * (0.4f + 0.6f * alpha)).coerceAtLeast(2f)
        drawCircle(p.color.copy(alpha = alpha * 0.4f), r * 1.6f, pt)
        drawCircle(p.color.copy(alpha = alpha), r, pt)
    }
}

fun DrawScope.drawBoostPad3D(
    cam: Camera3D,
    wx: Float,
    wy: Float,
    wz: Float,
    animTime: Float,
    color: Color = Color(0xFF22D3EE)
) {
    val pulse = 0.25f + 0.18f * sin(animTime * 6f)
    drawPrism3D(cam, wx - 0.52f, wy - 0.52f, wz, 1.04f, 1.04f, 0.10f, color, glowAlpha = pulse)
    val c = cam.project(wx, wy, wz + 0.15f)
    drawCircle(Color.White.copy(alpha = 0.5f + pulse), cam.scale * 0.22f, c, style = Stroke(width = 3f))
}

