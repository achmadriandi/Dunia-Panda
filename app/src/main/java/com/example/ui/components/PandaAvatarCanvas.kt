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
import com.example.data.AvatarStyle
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PandaAvatarCanvas(
    accessory: PandaAccessory,
    modifier: Modifier = Modifier,
    avatarStyle: AvatarStyle = AvatarStyle.BLOCKY,
    outfitColor: OutfitColor = OutfitColor.OCEAN,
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
        val cy = h * 0.44f + bounce * (h / 220f)
        val unit = minOf(w, h) * 0.24f
        val jacketMain = Color(outfitColor.primaryHex)
        val jacketAccent = Color(outfitColor.accentHex)

        if (avatarStyle == AvatarStyle.BLOCKY) {
            drawBlockyPanda(
                cx = cx,
                cy = cy,
                h = h,
                unit = unit,
                waveAngle = waveAngle,
                jacketMain = jacketMain,
                jacketAccent = jacketAccent,
                accessory = accessory
            )
        } else {
            drawClassicPanda(
                cx = cx,
                cy = cy + unit * 0.2f,
                h = h,
                headR = unit * 1.12f,
                waveAngle = waveAngle,
                jacketMain = jacketMain,
                jacketAccent = jacketAccent,
                accessory = accessory
            )
        }
    }
}

private fun DrawScope.drawBlockyPanda(
    cx: Float,
    cy: Float,
    h: Float,
    unit: Float,
    waveAngle: Float,
    jacketMain: Color,
    jacketAccent: Color,
    accessory: PandaAccessory
) {
    // Ground shadow
    drawOval(
        color = Color(0x24000000),
        topLeft = Offset(cx - unit * 1.05f, h * 0.88f),
        size = Size(unit * 2.1f, unit * 0.28f)
    )

    val torsoTop = cy + unit * 0.72f
    val torsoW = unit * 1.28f
    val torsoH = unit * 1.08f

    // Blocky legs
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx - unit * 0.56f, torsoTop + torsoH - unit * 0.08f),
        size = Size(unit * 0.48f, unit * 0.62f),
        cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
    )
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx + unit * 0.08f, torsoTop + torsoH - unit * 0.08f),
        size = Size(unit * 0.48f, unit * 0.62f),
        cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
    )
    // Sneakers
    drawRoundRect(
        color = jacketAccent,
        topLeft = Offset(cx - unit * 0.60f, torsoTop + torsoH + unit * 0.36f),
        size = Size(unit * 0.52f, unit * 0.22f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )
    drawRoundRect(
        color = jacketAccent,
        topLeft = Offset(cx + unit * 0.08f, torsoTop + torsoH + unit * 0.36f),
        size = Size(unit * 0.52f, unit * 0.22f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )

    // Left waving blocky arm
    rotate(degrees = waveAngle, pivot = Offset(cx - torsoW * 0.56f, torsoTop + unit * 0.2f)) {
        drawRoundRect(
            color = Color(0xFF272C37),
            topLeft = Offset(cx - torsoW * 0.92f, torsoTop),
            size = Size(unit * 0.44f, unit * 0.92f),
            cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
        )
        drawRoundRect(
            color = jacketMain,
            topLeft = Offset(cx - torsoW * 0.92f, torsoTop),
            size = Size(unit * 0.44f, unit * 0.48f),
            cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
        )
    }

    // Right blocky arm
    drawRoundRect(
        color = Color(0xFF272C37),
        topLeft = Offset(cx + torsoW * 0.52f, torsoTop),
        size = Size(unit * 0.44f, unit * 0.92f),
        cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
    )
    drawRoundRect(
        color = jacketMain,
        topLeft = Offset(cx + torsoW * 0.52f, torsoTop),
        size = Size(unit * 0.44f, unit * 0.48f),
        cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
    )

    // Blocky Torso with 3D right bevel
    drawRoundRect(
        color = jacketMain,
        topLeft = Offset(cx - torsoW / 2f, torsoTop),
        size = Size(torsoW, torsoH),
        cornerRadius = CornerRadius(unit * 0.18f, unit * 0.18f)
    )
    // Torso center zipper / badge
    drawRoundRect(
        color = jacketAccent,
        topLeft = Offset(cx - torsoW * 0.16f, torsoTop + unit * 0.12f),
        size = Size(torsoW * 0.32f, torsoH * 0.72f),
        cornerRadius = CornerRadius(unit * 0.10f, unit * 0.10f)
    )
    drawCircle(
        color = Color(0xFFFFD166),
        radius = unit * 0.13f,
        center = Offset(cx, torsoTop + torsoH * 0.45f)
    )

    // Blocky Ears
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx - unit * 1.02f, cy - unit * 1.06f),
        size = Size(unit * 0.54f, unit * 0.54f),
        cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx + unit * 0.48f, cy - unit * 1.06f),
        size = Size(unit * 0.54f, unit * 0.54f),
        cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(cx - unit * 0.89f, cy - unit * 0.93f),
        size = Size(unit * 0.28f, unit * 0.28f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(cx + unit * 0.61f, cy - unit * 0.93f),
        size = Size(unit * 0.28f, unit * 0.28f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )

    // Blocky 3D Head
    val headW = unit * 1.95f
    val headH = unit * 1.62f
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(cx - headW / 2f + unit * 0.08f, cy - headH / 2f + unit * 0.06f),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(unit * 0.36f, unit * 0.36f)
    )
    drawRoundRect(
        color = Color(0xFFFFFEFA),
        topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(unit * 0.36f, unit * 0.36f)
    )
    drawRoundRect(
        color = Color(0x22000000),
        topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(unit * 0.36f, unit * 0.36f),
        style = Stroke(width = 2.5f)
    )

    // Blocky Eye patches
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx - unit * 0.70f, cy - unit * 0.34f),
        size = Size(unit * 0.50f, unit * 0.54f),
        cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx + unit * 0.20f, cy - unit * 0.34f),
        size = Size(unit * 0.50f, unit * 0.54f),
        cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f)
    )

    // Bright cartoon eyes
    drawCircle(Color.White, unit * 0.16f, Offset(cx - unit * 0.44f, cy - unit * 0.09f))
    drawCircle(Color.White, unit * 0.16f, Offset(cx + unit * 0.44f, cy - unit * 0.09f))
    drawCircle(Color(0xFF0F172A), unit * 0.10f, Offset(cx - unit * 0.42f, cy - unit * 0.09f))
    drawCircle(Color(0xFF0F172A), unit * 0.10f, Offset(cx + unit * 0.42f, cy - unit * 0.09f))
    drawCircle(Color.White, unit * 0.045f, Offset(cx - unit * 0.46f, cy - unit * 0.14f))
    drawCircle(Color.White, unit * 0.045f, Offset(cx + unit * 0.38f, cy - unit * 0.14f))

    // Cheeks & smile
    drawRoundRect(
        color = Color(0xFFFF8FAB),
        topLeft = Offset(cx - unit * 0.80f, cy + unit * 0.20f),
        size = Size(unit * 0.30f, unit * 0.16f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFFFF8FAB),
        topLeft = Offset(cx + unit * 0.50f, cy + unit * 0.20f),
        size = Size(unit * 0.30f, unit * 0.16f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF212630),
        topLeft = Offset(cx - unit * 0.16f, cy + unit * 0.10f),
        size = Size(unit * 0.32f, unit * 0.18f),
        cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
    )
    val smilePath = Path().apply {
        moveTo(cx - unit * 0.22f, cy + unit * 0.38f)
        quadraticTo(cx, cy + unit * 0.56f, cx + unit * 0.22f, cy + unit * 0.38f)
    }
    drawPath(
        path = smilePath,
        color = Color(0xFF212630),
        style = Stroke(width = unit * 0.08f, cap = StrokeCap.Round)
    )

    drawAccessory(accessory, cx, cy, unit * 0.94f)
}

private fun DrawScope.drawClassicPanda(
    cx: Float,
    cy: Float,
    h: Float,
    headR: Float,
    waveAngle: Float,
    jacketMain: Color,
    jacketAccent: Color,
    accessory: PandaAccessory
) {
    drawOval(
        color = Color(0x22000000),
        topLeft = Offset(cx - headR * 0.9f, h * 0.88f),
        size = Size(headR * 1.8f, headR * 0.28f)
    )

    drawOval(
        color = jacketMain,
        topLeft = Offset(cx - headR * 0.85f, cy + headR * 0.45f),
        size = Size(headR * 1.7f, headR * 1.25f)
    )
    drawOval(
        color = jacketAccent.copy(alpha = 0.35f),
        topLeft = Offset(cx - headR * 0.56f, cy + headR * 0.58f),
        size = Size(headR * 1.12f, headR * 0.96f)
    )
    drawOval(
        color = Color.White,
        topLeft = Offset(cx - headR * 0.45f, cy + headR * 0.64f),
        size = Size(headR * 0.90f, headR * 0.80f)
    )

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

    drawOval(
        color = Color(0xFF282C34),
        topLeft = Offset(cx + headR * 0.62f, cy + headR * 0.55f),
        size = Size(headR * 0.48f, headR * 0.78f)
    )

    drawCircle(Color(0xFF282C34), headR * 0.36f, Offset(cx - headR * 0.78f, cy - headR * 0.74f))
    drawCircle(Color(0xFF282C34), headR * 0.36f, Offset(cx + headR * 0.78f, cy - headR * 0.74f))
    drawCircle(Color(0xFF454B57), headR * 0.18f, Offset(cx - headR * 0.78f, cy - headR * 0.74f))
    drawCircle(Color(0xFF454B57), headR * 0.18f, Offset(cx + headR * 0.78f, cy - headR * 0.74f))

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

    drawCircle(Color.White, headR * 0.16f, Offset(cx - headR * 0.40f, cy - headR * 0.10f))
    drawCircle(Color.White, headR * 0.16f, Offset(cx + headR * 0.40f, cy - headR * 0.10f))
    drawCircle(Color(0xFF1A1C20), headR * 0.10f, Offset(cx - headR * 0.38f, cy - headR * 0.10f))
    drawCircle(Color(0xFF1A1C20), headR * 0.10f, Offset(cx + headR * 0.38f, cy - headR * 0.10f))
    drawCircle(Color.White, headR * 0.045f, Offset(cx - headR * 0.42f, cy - headR * 0.15f))
    drawCircle(Color.White, headR * 0.045f, Offset(cx + headR * 0.34f, cy - headR * 0.15f))

    drawOval(Color(0xFFFF8FAB), Offset(cx - headR * 0.84f, cy + headR * 0.12f), Size(headR * 0.36f, headR * 0.22f))
    drawOval(Color(0xFFFF8FAB), Offset(cx + headR * 0.48f, cy + headR * 0.12f), Size(headR * 0.36f, headR * 0.22f))

    drawOval(Color(0xFF282C34), Offset(cx - headR * 0.15f, cy + headR * 0.08f), Size(headR * 0.30f, headR * 0.20f))
    val smilePath = Path().apply {
        moveTo(cx - headR * 0.22f, cy + headR * 0.36f)
        quadraticTo(cx, cy + headR * 0.56f, cx + headR * 0.22f, cy + headR * 0.36f)
    }
    drawPath(smilePath, Color(0xFF282C34), style = Stroke(width = headR * 0.08f, cap = StrokeCap.Round))

    drawAccessory(accessory, cx, cy, headR)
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
        PandaAccessory.PANDA_BEANIE -> {
            val topY = cy - headR * 0.86f
            drawArc(
                color = Color(0xFF22C55E),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - headR * 0.64f, topY - headR * 0.58f),
                size = Size(headR * 1.28f, headR * 1.05f)
            )
            drawRoundRect(
                color = Color(0xFF15803D),
                topLeft = Offset(cx - headR * 0.68f, topY - headR * 0.14f),
                size = Size(headR * 1.36f, headR * 0.22f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Bamboo sprout on top
            drawLine(
                color = Color(0xFF16A34A),
                start = Offset(cx, topY - headR * 0.55f),
                end = Offset(cx, topY - headR * 0.82f),
                strokeWidth = headR * 0.10f,
                cap = StrokeCap.Round
            )
            drawOval(
                color = Color(0xFF4ADE80),
                topLeft = Offset(cx - headR * 0.30f, topY - headR * 0.92f),
                size = Size(headR * 0.32f, headR * 0.16f)
            )
            drawOval(
                color = Color(0xFF86EFAC),
                topLeft = Offset(cx, topY - headR * 0.90f),
                size = Size(headR * 0.30f, headR * 0.15f)
            )
        }
        PandaAccessory.BELL_COLLAR -> {
            val collarY = cy + headR * 0.84f
            drawRoundRect(
                color = Color(0xFFF43F5E),
                topLeft = Offset(cx - headR * 0.64f, collarY),
                size = Size(headR * 1.28f, headR * 0.22f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = headR * 0.20f,
                center = Offset(cx, collarY + headR * 0.24f)
            )
            drawCircle(
                color = Color(0xFFB45309),
                radius = headR * 0.06f,
                center = Offset(cx, collarY + headR * 0.26f)
            )
        }
        PandaAccessory.STAR_GLASSES -> {
            val eyeY = cy - headR * 0.10f
            drawStar(Offset(cx - headR * 0.44f, eyeY), headR * 0.32f, Color(0xFFFFD166))
            drawStar(Offset(cx + headR * 0.44f, eyeY), headR * 0.32f, Color(0xFFFFD166))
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
            drawOval(Color(0xFFFF5D8F), Offset(bowX - headR * 0.42f, bowY - headR * 0.22f), Size(headR * 0.42f, headR * 0.38f))
            drawOval(Color(0xFF3A86FF), Offset(bowX, bowY - headR * 0.22f), Size(headR * 0.42f, headR * 0.38f))
            drawCircle(Color(0xFFFFD166), headR * 0.13f, Offset(bowX, bowY - headR * 0.03f))
        }
        PandaAccessory.EXPLORER_HAT -> {
            val hatY = cy - headR * 0.88f
            drawRoundRect(
                color = Color(0xFFD4A373),
                topLeft = Offset(cx - headR * 0.52f, hatY - headR * 0.48f),
                size = Size(headR * 1.04f, headR * 0.50f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawOval(Color(0xFFBC8A5F), Offset(cx - headR * 0.92f, hatY - headR * 0.10f), Size(headR * 1.84f, headR * 0.26f))
            drawRoundRect(
                color = Color(0xFF2FA84F),
                topLeft = Offset(cx - headR * 0.52f, hatY - headR * 0.16f),
                size = Size(headR * 1.04f, headR * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
        PandaAccessory.GAMER_HEADSET -> {
            val arcTop = cy - headR * 1.04f
            drawArc(
                color = Color(0xFF1E293B),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - headR * 1.06f, arcTop),
                size = Size(headR * 2.12f, headR * 1.95f),
                style = Stroke(width = headR * 0.16f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = Color(0xFF06B6D4),
                topLeft = Offset(cx - headR * 1.22f, cy - headR * 0.32f),
                size = Size(headR * 0.30f, headR * 0.64f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFF06B6D4),
                topLeft = Offset(cx + headR * 0.92f, cy - headR * 0.32f),
                size = Size(headR * 0.30f, headR * 0.64f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        PandaAccessory.NINJA_BAND -> {
            val bandY = cy - headR * 0.62f
            drawRoundRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(cx - headR * 1.04f, bandY),
                size = Size(headR * 2.08f, headR * 0.24f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = Color(0xFFCBD5E1),
                topLeft = Offset(cx - headR * 0.34f, bandY + headR * 0.03f),
                size = Size(headR * 0.68f, headR * 0.18f),
                cornerRadius = CornerRadius(6f, 6f)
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
        PandaAccessory.CYBER_VISOR -> {
            val eyeY = cy - headR * 0.26f
            drawRoundRect(
                color = Color(0xCC06B6D4),
                topLeft = Offset(cx - headR * 0.82f, eyeY),
                size = Size(headR * 1.64f, headR * 0.36f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = Color(0xFF38BDF8),
                topLeft = Offset(cx - headR * 0.82f, eyeY),
                size = Size(headR * 1.64f, headR * 0.36f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = headR * 0.07f)
            )
        }
        PandaAccessory.WIZARD_HAT -> {
            val hatBaseY = cy - headR * 0.82f
            val cone = Path().apply {
                moveTo(cx - headR * 0.62f, hatBaseY)
                lineTo(cx + headR * 0.12f, hatBaseY - headR * 0.96f)
                lineTo(cx + headR * 0.62f, hatBaseY)
                close()
            }
            drawPath(cone, Color(0xFF7C3AED))
            drawOval(Color(0xFF5B21B6), Offset(cx - headR * 0.94f, hatBaseY - headR * 0.12f), Size(headR * 1.88f, headR * 0.24f))
            drawStar(Offset(cx, hatBaseY - headR * 0.36f), headR * 0.16f, Color(0xFFFFD166))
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
        PandaAccessory.ANGEL_HALO -> {
            drawOval(
                color = Color(0xFFFFD166),
                topLeft = Offset(cx - headR * 0.66f, cy - headR * 1.38f),
                size = Size(headR * 1.32f, headR * 0.34f),
                style = Stroke(width = headR * 0.11f)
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
