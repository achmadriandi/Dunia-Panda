package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
        GameZone.BLOX_THREE -> R.drawable.img_hero_arena
        GameZone.OBBY -> R.drawable.img_world_obby
        GameZone.TYCOON -> R.drawable.img_world_tycoon
        GameZone.DISASTER -> R.drawable.img_world_disaster
        GameZone.PETS -> R.drawable.img_world_pets
        GameZone.RACING -> R.drawable.img_world_racing
        GameZone.SANDBOX -> R.drawable.img_world_sandbox
        GameZone.KITCHEN -> R.drawable.img_zone_kitchen
        GameZone.CLINIC -> R.drawable.img_zone_clinic
        GameZone.MARKET -> R.drawable.img_zone_market
        GameZone.COLORING -> R.drawable.img_world_coloring
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = zone.title,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
