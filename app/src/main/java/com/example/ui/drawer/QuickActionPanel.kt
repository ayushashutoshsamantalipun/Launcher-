package com.example.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity
import com.example.data.model.BatteryTelemetry
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.ui.components.AppIconTile

@Composable
fun QuickActionPanel(
    settings: LauncherSettings,
    battery: BatteryTelemetry,
    torchEnabled: Boolean,
    profiles: List<ProfileEntity>,
    pinnedApps: List<InstalledApp>,
    onToggleTorch: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenDisplay: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleMute: () -> Unit,
    onScreenshotNotice: () -> Unit,
    onActivateProfile: (ProfileEntity) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("quick_action_panel_root")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${battery.percent}%" +
                                    (if (battery.isCharging) " Charging" else "") +
                                    (if (battery.isPowerSaveMode) " • Battery Saver On" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = "Open settings")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close quick actions")
                        }
                    }
                }

                // 2 rows of native quick tiles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickTileButton(
                        icon = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        label = if (torchEnabled) "Flash On" else "Flashlight",
                        active = torchEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleTorch
                    )
                    QuickTileButton(
                        icon = Icons.Filled.Wifi,
                        label = "Wi-Fi",
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenWifi
                    )
                    QuickTileButton(
                        icon = Icons.Filled.Bluetooth,
                        label = "Bluetooth",
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBluetooth
                    )
                    QuickTileButton(
                        icon = Icons.Filled.Brightness6,
                        label = "Display",
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDisplay
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickTileButton(
                        icon = Icons.Filled.DarkMode,
                        label = "Theme",
                        active = true,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleTheme
                    )
                    QuickTileButton(
                        icon = if (settings.soundGlobalMute) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        label = if (settings.soundGlobalMute) "Muted" else "Sounds",
                        active = !settings.soundGlobalMute && settings.soundEffectsEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleMute
                    )
                    QuickTileButton(
                        icon = Icons.Filled.Screenshot,
                        label = "Screenshot",
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onScreenshotNotice
                    )
                }

                // Instant Profile Switcher
                if (profiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Local Profiles", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profiles, key = { it.id }) { profile ->
                                FilterChip(
                                    selected = profile.isActive,
                                    onClick = { onActivateProfile(profile) },
                                    label = { Text(profile.name) }
                                )
                            }
                        }
                    }
                }

                // Quick App Shortcuts
                if (pinnedApps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pinned Shortcuts", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(pinnedApps.take(8), key = { it.packageName }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = settings.iconShape,
                                    baseIconSize = 44.dp,
                                    globalScale = 1.0f,
                                    showLabel = true,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        onLaunchApp(app)
                                        onDismiss()
                                    },
                                    onLongClick = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTileButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}
