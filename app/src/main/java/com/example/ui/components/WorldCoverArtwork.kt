package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.GameZone

@Composable
fun WorldCoverArtwork(
    zone: GameZone,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (zone) {
        GameZone.BLOX_THREE, GameZone.OBBY -> R.drawable.img_world_obby
        GameZone.TYCOON -> R.drawable.img_world_tycoon
        GameZone.DISASTER -> R.drawable.img_world_disaster
        GameZone.PETS -> R.drawable.img_world_pets
        GameZone.KITCHEN -> R.drawable.img_zone_kitchen
        GameZone.CLINIC -> R.drawable.img_zone_clinic
        GameZone.MARKET -> R.drawable.img_zone_market
        GameZone.RACING, GameZone.SANDBOX, GameZone.COLORING -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = zone.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        when (zone) {
            GameZone.RACING -> RacingProceduralCover(modifier)
            GameZone.SANDBOX -> SandboxProceduralCover(modifier)
            else -> ColoringProceduralCover(modifier)
        }
    }
}

@Composable
private fun RacingProceduralCover(modifier: Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF06B6D4)))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Perspective race track
            val road = Path().apply {
                moveTo(w * 0.36f, h * 0.15f)
                lineTo(w * 0.64f, h * 0.15f)
                lineTo(w * 0.94f, h)
                lineTo(w * 0.06f, h)
                close()
            }
            drawPath(road, Color(0xFF334155))
            // Curbs
            drawLine(Color(0xFFEF4444), Offset(w * 0.36f, h * 0.15f), Offset(w * 0.06f, h), strokeWidth = 10f)
            drawLine(Color(0xFFEF4444), Offset(w * 0.64f, h * 0.15f), Offset(w * 0.94f, h), strokeWidth = 10f)
            // Lane stripes
            for (i in 0..4) {
                val t = 0.25f + i * 0.16f
                drawRoundRect(
                    color = Color(0xFFFDE047),
                    topLeft = Offset(w * 0.485f, h * t),
                    size = Size(w * 0.03f, h * 0.08f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            // Blocky Turbo Kart in foreground
            drawRoundRect(
                color = Color(0xFFF43F5E),
                topLeft = Offset(w * 0.34f, h * 0.56f),
                size = Size(w * 0.32f, h * 0.26f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                color = Color(0xFF38BDF8),
                topLeft = Offset(w * 0.41f, h * 0.46f),
                size = Size(w * 0.18f, h * 0.15f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Wheels
            drawRoundRect(Color(0xFF0F172A), Offset(w * 0.29f, h * 0.62f), Size(w * 0.08f, h * 0.18f), CornerRadius(10f, 10f))
            drawRoundRect(Color(0xFF0F172A), Offset(w * 0.63f, h * 0.62f), Size(w * 0.08f, h * 0.18f), CornerRadius(10f, 10f))
            // Nitro flames
            drawCircle(Color(0xFFF59E0B), radius = h * 0.09f, center = Offset(w * 0.44f, h * 0.85f))
            drawCircle(Color(0xFFFDE047), radius = h * 0.06f, center = Offset(w * 0.56f, h * 0.86f))
            // Floating coins
            drawCircle(Color(0xFFFFD166), radius = h * 0.08f, center = Offset(w * 0.22f, h * 0.32f))
            drawCircle(Color(0xFFFFD166), radius = h * 0.07f, center = Offset(w * 0.78f, h * 0.28f))
        }
    }
}

@Composable
private fun SandboxProceduralCover(modifier: Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFFDCFCE7)))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val blockColors = listOf(
                Color(0xFF22C55E),
                Color(0xFF3B82F6),
                Color(0xFFF59E0B),
                Color(0xFFEC4899),
                Color(0xFF8B5CF6)
            )
            val cols = 6
            val bw = w * 0.13f
            val bh = h * 0.18f
            val startX = w * 0.11f
            // Stacked 3D-beveled toy blocks
            for (c in 0 until cols) {
                val stackHeight = when (c) {
                    0 -> 2
                    1 -> 3
                    2 -> 4
                    3 -> 2
                    4 -> 3
                    else -> 2
                }
                for (r in 0 until stackHeight) {
                    val x = startX + c * bw * 1.04f
                    val y = h * 0.78f - r * bh
                    val col = blockColors[(c + r) % blockColors.size]
                    drawRoundRect(
                        color = col.copy(alpha = 0.75f),
                        topLeft = Offset(x + 5f, y + 5f),
                        size = Size(bw * 0.94f, bh * 0.92f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, y),
                        size = Size(bw * 0.94f, bh * 0.92f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    // Top stud highlight
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(x + bw * 0.22f, y - bh * 0.10f),
                        size = Size(bw * 0.50f, bh * 0.14f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            // Goal star floating over tallest tower
            drawStar(Offset(startX + bw * 2.5f, h * 0.14f), h * 0.11f, Color(0xFFFFD166))
        }
    }
}

@Composable
private fun ColoringProceduralCover(modifier: Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFFF0E4FF), Color(0xFFFFE4E6), Color(0xFFFEF3C7)))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val palette = listOf(
                Color(0xFFF43F5E),
                Color(0xFFF59E0B),
                Color(0xFF10B981),
                Color(0xFF3B82F6),
                Color(0xFF7C3AED)
            )
            palette.forEachIndexed { idx, col ->
                val cx = w * (0.18f + idx * 0.16f)
                val cy = h * (if (idx % 2 == 0) 0.42f else 0.60f)
                drawCircle(col.copy(alpha = 0.25f), radius = h * 0.17f, center = Offset(cx, cy))
                drawCircle(col, radius = h * 0.12f, center = Offset(cx, cy))
                drawCircle(Color.White, radius = h * 0.12f, center = Offset(cx, cy), style = Stroke(width = 4f))
            }
        }
    }
}
