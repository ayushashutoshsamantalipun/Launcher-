package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HomeItemEntity
import com.example.data.model.BatteryTelemetry
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.ui.components.AppIconTile

@Composable
fun DockBar(
    dockItems: List<HomeItemEntity>,
    appMap: Map<String, InstalledApp>,
    settings: LauncherSettings,
    battery: BatteryTelemetry,
    lowPowerMode: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressDockApp: (HomeItemEntity, InstalledApp) -> Unit,
    onExpandDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenPages: () -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dockRevealed by remember(settings.dockAutoHide) { mutableStateOf(!settings.dockAutoHide) }
    var overflowExpanded by remember { mutableStateOf(false) }

    val maxDock = settings.dockMaxApps.coerceIn(3, 7)
    val visibleDockItems = dockItems.take(maxDock)
    val bgColor = Color(settings.dockBackgroundArgb).copy(alpha = settings.dockBackgroundAlpha.coerceIn(0.15f, 0.98f))
    val pillShape = RoundedCornerShape(28.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
    ) {
        if (settings.dockAutoHide && !dockRevealed) {
            // Minimal reveal handle pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(96.dp)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable { dockRevealed = true }
                    .pointerInput(Unit) {
                        var dragSum = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragSum < -36f) dockRevealed = true
                                dragSum = 0f
                            },
                            onVerticalDrag = { _, dy -> dragSum += dy }
                        )
                    }
                    .testTag("dock_reveal_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.75f))
                )
            }
        }

        AnimatedVisibility(
            visible = !settings.dockAutoHide || dockRevealed,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            var swipeUpAccum by remember { mutableFloatStateOf(0f) }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .widthIn(min = 240.dp, max = 720.dp)
                    .clip(pillShape)
                    .background(bgColor)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), pillShape)
                    .pointerInput(settings.dockAutoHide) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (swipeUpAccum < -52f) {
                                    onExpandDrawer()
                                } else if (swipeUpAccum > 52f && settings.dockAutoHide) {
                                    dockRevealed = false
                                }
                                swipeUpAccum = 0f
                            },
                            onVerticalDrag = { _, dy -> swipeUpAccum += dy }
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("launcher_dock_bar")
            ) {
                // Quick App Drawer trigger
                IconButton(
                    onClick = onExpandDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .testTag("dock_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = stringResource(R.string.cd_open_drawer),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                visibleDockItems.forEach { dockItem ->
                    val app = appMap[dockItem.packageName]
                    if (app != null) {
                        AppIconTile(
                            app = app,
                            iconShape = settings.iconShape,
                            baseIconSize = settings.dockIconSizeDp.dp,
                            globalScale = 1.0f,
                            showLabel = false,
                            monochrome = false,
                            tintColor = if (settings.homeIconTintEnabled) Color(settings.homeIconTintArgb) else null,
                            battery = battery,
                            batteryBadgeStyle = settings.batteryBadgeStyle,
                            liveBatteryEffect = settings.liveBatteryIconEffect,
                            lowPowerFallback = lowPowerMode,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressDockApp(dockItem, app) }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Dock Overflow Menu (Settings entry point #4)
                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .testTag("dock_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Dock menu",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Launcher Settings") },
                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Widgets") },
                            leadingIcon = { Icon(Icons.Filled.Widgets, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenWidgets()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Wallpapers") },
                            leadingIcon = { Icon(Icons.Filled.Wallpaper, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenWallpapers()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Manage Pages") },
                            leadingIcon = { Icon(Icons.Filled.Pages, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenPages()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Switch Profile") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenProfiles()
                            }
                        )
                    }
                }
            }
        }
    }
}
