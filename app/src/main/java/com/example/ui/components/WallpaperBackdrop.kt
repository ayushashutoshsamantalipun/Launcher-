package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HomePageEntity
import com.example.data.model.WallpaperSourceType

@Composable
fun WallpaperBackdrop(
    page: HomePageEntity?,
    animatedEnabled: Boolean,
    pauseForBatterySaver: Boolean,
    modifier: Modifier = Modifier
) {
    val type = runCatching {
        WallpaperSourceType.valueOf(page?.wallpaperType ?: WallpaperSourceType.CURATED_AURORA.name)
    }.getOrDefault(WallpaperSourceType.CURATED_AURORA)

    Box(modifier = modifier.fillMaxSize()) {
        when (type) {
            WallpaperSourceType.SYSTEM_LIVE -> {
                // Transparent so Android system live wallpaper shines through windowShowWallpaper=true
                Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
            }
            WallpaperSourceType.CURATED_AURORA -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_aurora_1796234659680),
                    contentDescription = "Aurora tablet wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            WallpaperSourceType.CURATED_DUNES -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_dunes_1796234660983),
                    contentDescription = "Twilight dunes tablet wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            WallpaperSourceType.CURATED_OBSIDIAN -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_obsidian_1796234661382),
                    contentDescription = "Obsidian monoliths tablet wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            WallpaperSourceType.LOCAL_IMAGE_URI -> {
                val ref = page?.wallpaperRef.orEmpty()
                if (ref.isNotBlank()) {
                    AsyncImage(
                        model = ref,
                        contentDescription = "Local custom wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_aurora_1796234659680),
                        contentDescription = "Fallback aurora wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            WallpaperSourceType.SOLID_COLOR -> {
                val argb = page?.wallpaperRef?.toLongOrNull() ?: 0xFF0B1120L
                Box(modifier = Modifier.fillMaxSize().background(Color(argb)))
            }
            WallpaperSourceType.ANIMATED_AMBIENT -> {
                AmbientAuroraCanvas(paused = pauseForBatterySaver)
            }
        }

        // Optional subtle animated ambient sheen overlay if animated wallpapers are enabled & not in battery saver
        if (animatedEnabled && !pauseForBatterySaver && type != WallpaperSourceType.ANIMATED_AMBIENT && type != WallpaperSourceType.SYSTEM_LIVE) {
            AmbientSheenOverlay()
        }
    }
}

@Composable
private fun AmbientAuroraCanvas(paused: Boolean) {
    val phase = if (paused) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "ambient_wp")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "phase"
        )
        anim
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF050A18), Color(0xFF0F172A), Color(0xFF091B2C)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x6622D3EE), Color.Transparent),
                center = Offset(size.width * (0.25f + phase * 0.45f), size.height * 0.35f),
                radius = size.minDimension * 0.65f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55A78BFA), Color.Transparent),
                center = Offset(size.width * (0.78f - phase * 0.35f), size.height * 0.68f),
                radius = size.minDimension * 0.6f
            )
        )
    }
}

@Composable
private fun AmbientSheenOverlay() {
    val transition = rememberInfiniteTransition(label = "sheen")
    val shift by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x2222D3EE), Color.Transparent),
                center = Offset(size.width * shift, size.height * 0.25f),
                radius = size.minDimension * 0.55f
            )
        )
    }
}
