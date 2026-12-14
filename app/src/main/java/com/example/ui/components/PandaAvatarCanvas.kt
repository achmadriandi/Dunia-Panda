package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.PandaAccessory
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PandaAvatarCanvas(
    accessory: PandaAccessory,
    modifier: Modifier = Modifier,
    isHappyBounce: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "panda_anim")
    val bounce by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isHappyBounce) -6f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "panda_bounce"
    )
    val waveAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "panda_wave"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.56f + bounce * (h / 200f)
        val headR = minOf(w, h) * 0.28f

        // Soft shadow under panda
        drawOval(
            color = Color(0x22000000),
            topLeft = Offset(cx - headR * 0.9f, h * 0.88f),
            size = Size(headR * 1.8f, headR * 0.28f)
        )

        // Body
        drawOval(
            color = Color(0xFF282C34),
            topLeft = Offset(cx - headR * 0.85f, cy + headR * 0.45f),
            size = Size(headR * 1.7f, headR * 1.25f)
        )
        drawOval(
            color = Color.White,
            topLeft = Offset(cx - headR * 0.56f, cy + headR * 0.58f),
            size = Size(headR * 1.12f, headR * 0.96f)
        )

        // Left waving arm
        rotate(degrees = waveAngle, pivot = Offset(cx - headR * 0.65f, cy + headR * 0.72f)) {
            drawOval(
                color = Color(0xFF282C34),
                topLeft = Offset(cx - headR * 1.18f, cy + headR * 0.35f),
                size = Size(headR * 0.52f, headR * 0.85f)
            )
            drawCircle(
                color = Color(0xFFFFB5C2),
                radius = headR * 0.1f,
                center = Offset(cx - headR * 0.92f, cy + headR * 0.52f)
            )
        }

        // Right arm
        drawOval(
            color = Color(0xFF282C34),
            topLeft = Offset(cx + headR * 0.62f, cy + headR * 0.55f),
            size = Size(headR * 0.48f, headR * 0.78f)
        )

        // Ears
        drawCircle(
            color = Color(0xFF282C34),
            radius = headR * 0.36f,
            center = Offset(cx - headR * 0.78f, cy - headR * 0.74f)
        )
        drawCircle(
            color = Color(0xFF282C34),
            radius = headR * 0.36f,
            center = Offset(cx + headR * 0.78f, cy - headR * 0.74f)
        )
        drawCircle(
            color = Color(0xFF454B57),
            radius = headR * 0.18f,
            center = Offset(cx - headR * 0.78f, cy - headR * 0.74f)
        )
        drawCircle(
            color = Color(0xFF454B57),
            radius = headR * 0.18f,
            center = Offset(cx + headR * 0.78f, cy - headR * 0.74f)
        )

        // Head
        drawOval(
            color = Color(0xFFFFFEFA),
            topLeft = Offset(cx - headR * 1.05f, cy - headR * 0.92f),
            size = Size(headR * 2.1f, headR * 1.85f)
        )
        drawOval(
            color = Color(0x18000000),
            topLeft = Offset(cx - headR * 1.05f, cy - headR * 0.92f),
            size = Size(headR * 2.1f, headR * 1.85f),
            style = Stroke(width = 2.5f)
        )

        // Eye patches
        rotate(degrees = -16f, pivot = Offset(cx - headR * 0.42f, cy - headR * 0.08f)) {
            drawOval(
                color = Color(0xFF282C34),
                topLeft = Offset(cx - headR * 0.68f, cy - headR * 0.36f),
                size = Size(headR * 0.52f, headR * 0.64f)
            )
        }
        rotate(degrees = 16f, pivot = Offset(cx + headR * 0.42f, cy - headR * 0.08f)) {
            drawOval(
                color = Color(0xFF282C34),
                topLeft = Offset(cx + headR * 0.16f, cy - headR * 0.36f),
                size = Size(headR * 0.52f, headR * 0.64f)
            )
        }

        // Sparkling eyes
        drawCircle(Color.White, headR * 0.16f, Offset(cx - headR * 0.40f, cy - headR * 0.10f))
        drawCircle(Color.White, headR * 0.16f, Offset(cx + headR * 0.40f, cy - headR * 0.10f))
        drawCircle(Color(0xFF1A1C20), headR * 0.10f, Offset(cx - headR * 0.38f, cy - headR * 0.10f))
        drawCircle(Color(0xFF1A1C20), headR * 0.10f, Offset(cx + headR * 0.38f, cy - headR * 0.10f))
        drawCircle(Color.White, headR * 0.045f, Offset(cx - headR * 0.42f, cy - headR * 0.15f))
        drawCircle(Color.White, headR * 0.045f, Offset(cx + headR * 0.34f, cy - headR * 0.15f))

        // Rosy cheeks
        drawOval(
            color = Color(0xFFFF8FAB),
            topLeft = Offset(cx - headR * 0.84f, cy + headR * 0.12f),
            size = Size(headR * 0.36f, headR * 0.22f)
        )
        drawOval(
            color = Color(0xFFFF8FAB),
            topLeft = Offset(cx + headR * 0.48f, cy + headR * 0.12f),
            size = Size(headR * 0.36f, headR * 0.22f)
        )

        // Nose & smile
        drawOval(
            color = Color(0xFF282C34),
            topLeft = Offset(cx - headR * 0.15f, cy + headR * 0.08f),
            size = Size(headR * 0.30f, headR * 0.20f)
        )
        val smilePath = Path().apply {
            moveTo(cx - headR * 0.22f, cy + headR * 0.36f)
            quadraticTo(cx, cy + headR * 0.56f, cx + headR * 0.22f, cy + headR * 0.36f)
        }
        drawPath(
            path = smilePath,
            color = Color(0xFF282C34),
            style = Stroke(width = headR * 0.08f, cap = StrokeCap.Round)
        )

        // Equipped accessory overlay
        drawAccessory(accessory, cx, cy, headR)
    }
}

private fun DrawScope.drawAccessory(
    accessory: PandaAccessory,
    cx: Float,
    cy: Float,
    headR: Float
) {
    when (accessory) {
        PandaAccessory.NONE -> Unit
        PandaAccessory.CHEF_HAT -> {
            val topY = cy - headR * 0.90f
            drawCircle(Color.White, headR * 0.38f, Offset(cx - headR * 0.28f, topY - headR * 0.42f))
            drawCircle(Color.White, headR * 0.44f, Offset(cx, topY - headR * 0.50f))
            drawCircle(Color.White, headR * 0.38f, Offset(cx + headR * 0.28f, topY - headR * 0.42f))
            drawRoundRect(
                color = Color(0xFFF3F6F9),
                topLeft = Offset(cx - headR * 0.55f, topY - headR * 0.32f),
                size = Size(headR * 1.1f, headR * 0.36f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFFFF5D8F),
                topLeft = Offset(cx - headR * 0.55f, topY - headR * 0.08f),
                size = Size(headR * 1.1f, headR * 0.12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        PandaAccessory.STAR_GLASSES -> {
            val eyeY = cy - headR * 0.10f
            drawStar(Offset(cx - headR * 0.42f, eyeY), headR * 0.32f, Color(0xFFFFD166))
            drawStar(Offset(cx + headR * 0.42f, eyeY), headR * 0.32f, Color(0xFFFFD166))
            drawLine(
                color = Color(0xFFFF9F1C),
                start = Offset(cx - headR * 0.14f, eyeY),
                end = Offset(cx + headR * 0.14f, eyeY),
                strokeWidth = headR * 0.09f,
                cap = StrokeCap.Round
            )
        }
        PandaAccessory.RAINBOW_BOW -> {
            val bowX = cx + headR * 0.62f
            val bowY = cy - headR * 0.80f
            drawOval(
                color = Color(0xFFFF5D8F),
                topLeft = Offset(bowX - headR * 0.42f, bowY - headR * 0.22f),
                size = Size(headR * 0.42f, headR * 0.38f)
            )
            drawOval(
                color = Color(0xFF3A86FF),
                topLeft = Offset(bowX, bowY - headR * 0.22f),
                size = Size(headR * 0.42f, headR * 0.38f)
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = headR * 0.13f,
                center = Offset(bowX, bowY - headR * 0.03f)
            )
        }
        PandaAccessory.EXPLORER_HAT -> {
            val hatY = cy - headR * 0.88f
            drawRoundRect(
                color = Color(0xFFD4A373),
                topLeft = Offset(cx - headR * 0.52f, hatY - headR * 0.48f),
                size = Size(headR * 1.04f, headR * 0.50f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawOval(
                color = Color(0xFFBC8A5F),
                topLeft = Offset(cx - headR * 0.92f, hatY - headR * 0.10f),
                size = Size(headR * 1.84f, headR * 0.26f)
            )
            drawRoundRect(
                color = Color(0xFF2FA84F),
                topLeft = Offset(cx - headR * 0.52f, hatY - headR * 0.16f),
                size = Size(headR * 1.04f, headR * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
        PandaAccessory.CROWN -> {
            val baseY = cy - headR * 0.84f
            val crownPath = Path().apply {
                moveTo(cx - headR * 0.48f, baseY)
                lineTo(cx - headR * 0.56f, baseY - headR * 0.52f)
                lineTo(cx - headR * 0.20f, baseY - headR * 0.22f)
                lineTo(cx, baseY - headR * 0.62f)
                lineTo(cx + headR * 0.20f, baseY - headR * 0.22f)
                lineTo(cx + headR * 0.56f, baseY - headR * 0.52f)
                lineTo(cx + headR * 0.48f, baseY)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFD166))
            drawCircle(Color(0xFFFF5D8F), headR * 0.08f, Offset(cx, baseY - headR * 0.20f))
            drawCircle(Color(0xFF3A86FF), headR * 0.07f, Offset(cx - headR * 0.34f, baseY - headR * 0.14f))
            drawCircle(Color(0xFF2FA84F), headR * 0.07f, Offset(cx + headR * 0.34f, baseY - headR * 0.14f))
        }
        PandaAccessory.ASTRONAUT -> {
            drawCircle(
                color = Color(0x403A86FF),
                radius = headR * 1.24f,
                center = Offset(cx, cy - headR * 0.05f)
            )
            drawCircle(
                color = Color(0xFF3A86FF),
                radius = headR * 1.24f,
                center = Offset(cx, cy - headR * 0.05f),
                style = Stroke(width = headR * 0.10f)
            )
        }
    }
}

fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val innerRadius = radius * 0.48f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angle = Math.toRadians((i * 36.0) - 90.0)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
