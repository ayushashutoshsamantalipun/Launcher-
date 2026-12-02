package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.BatteryBadgeStyle
import com.example.data.model.BatteryTelemetry
import com.example.data.model.IconShapeType
import com.example.data.model.InstalledApp
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.iconShapeFor

fun drawableToBitmapSafe(drawable: Drawable, sizePx: Int = 128): Bitmap {
    val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
    val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledApp,
    iconShape: IconShapeType,
    baseIconSize: Dp,
    globalScale: Float,
    showLabel: Boolean,
    monochrome: Boolean = false,
    tintColor: Color? = null,
    battery: BatteryTelemetry = BatteryTelemetry(),
    batteryBadgeStyle: BatteryBadgeStyle = BatteryBadgeStyle.PILL,
    liveBatteryEffect: Boolean = false,
    liveWeatherGlowColor: Color? = null,
    lowPowerFallback: Boolean = false,
    labelColor: Color = Color.White,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val combinedScale = (globalScale * app.iconScale).coerceIn(0.65f, 1.55f)
    val finalSize = (baseIconSize * combinedScale).coerceIn(38.dp, 88.dp)
    val shape = remember(iconShape) { iconShapeFor(iconShape) }

    val colorFilter = remember(monochrome, tintColor) {
        when {
            monochrome -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            tintColor != null -> ColorFilter.tint(tintColor.copy(alpha = 0.55f), androidx.compose.ui.graphics.BlendMode.SrcAtop)
            else -> null
        }
    }

    val pulseAlpha = if ((liveBatteryEffect || liveWeatherGlowColor != null) && !lowPowerFallback) {
        val infinite = rememberInfiniteTransition(label = "live_icon_pulse")
        val anim by infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        anim
    } else 0f

    val glowBorderColor = when {
        lowPowerFallback -> Color.Transparent
        liveBatteryEffect -> {
            val c = when {
                battery.isCharging -> EmeraldMint
                battery.percent <= 20 -> Color(0xFFFB7185)
                else -> WarmAmber
            }
            c.copy(alpha = pulseAlpha)
        }
        liveWeatherGlowColor != null -> liveWeatherGlowColor.copy(alpha = pulseAlpha)
        else -> Color.Transparent
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("app_tile_${app.packageName}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(finalSize + 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(finalSize)
                    .shadow(4.dp, shape, clip = false)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .then(
                        if (glowBorderColor != Color.Transparent) {
                            Modifier.border(2.dp, glowBorderColor, shape)
                        } else Modifier
                    )
            ) {
                if (!app.customIconUri.isNullOrBlank()) {
                    AsyncImage(
                        model = app.customIconUri,
                        contentDescription = app.displayLabel,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val bitmap = remember(app.packageName, app.icon) {
                        app.icon?.let { drawableToBitmapSafe(it) }?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = app.displayLabel,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = app.displayLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(finalSize * 0.55f)
                        )
                    }
                }
            }

            // Lock badge (top-start)
            if (app.isLocked) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked app",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            // Battery percentage badge (top-end)
            if (app.showBatteryBadge) {
                val badgeBg = when (batteryBadgeStyle) {
                    BatteryBadgeStyle.PILL -> MaterialTheme.colorScheme.primary
                    BatteryBadgeStyle.RING -> Color(0xFF0F172A)
                    BatteryBadgeStyle.MINIMAL -> Color.Black.copy(alpha = 0.65f)
                }
                val badgeFg = when (batteryBadgeStyle) {
                    BatteryBadgeStyle.PILL -> MaterialTheme.colorScheme.onPrimary
                    else -> if (battery.percent <= 20) Color(0xFFFB7185) else EmeraldMint
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .then(
                            if (batteryBadgeStyle == BatteryBadgeStyle.RING) {
                                Modifier.border(1.5.dp, badgeFg, RoundedCornerShape(10.dp))
                            } else Modifier
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${battery.percent}%",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }
            }

            // Emoji tag badge (bottom-end)
            if (app.emojiTag.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(text = app.emojiTag, fontSize = 10.sp)
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (app.labelTag.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = app.labelTag,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
