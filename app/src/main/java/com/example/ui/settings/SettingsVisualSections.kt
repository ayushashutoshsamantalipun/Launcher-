package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AnimationSpeed
import com.example.data.model.AppOpenAnimationType
import com.example.data.model.DrawerBackgroundMode
import com.example.data.model.DrawerLayoutMode
import com.example.data.model.DrawerSortMode
import com.example.data.model.GestureAction
import com.example.data.model.GestureTrigger
import com.example.data.model.IconPackInfo
import com.example.data.model.IconShapeType
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.data.model.PageTransitionType
import com.example.data.model.ThemeMode
import com.example.system.IconPackManager
import com.example.ui.components.drawableToBitmapSafe
import com.example.ui.theme.AccentColorPresets
import com.example.ui.theme.BundledFont
import com.example.ui.theme.iconShapeFor
import com.example.ui.theme.resolveLauncherFontFamily

@Composable
fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun SettingSliderCard(
    title: String,
    description: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    valueLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps
            )
        }
    }
}

@Composable
fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
fun HomeSettingsSection(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenPages: () -> Unit,
    onOpenWallpapers: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Layout & Free Placement")
        SettingToggleRow(
            title = "Free App Placement",
            description = "Place apps anywhere on the tablet canvas; snaps softly to invisible grid cells.",
            checked = settings.freePlacementEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(freePlacementEnabled = v) } }
        )
        SettingToggleRow(
            title = "Precise Placement (Allow Overlap)",
            description = "Disable grid snapping and allow pixel-level icon and sticker overlapping.",
            checked = settings.preciseOverlapMode,
            onCheckedChange = { v -> onUpdate { it.copy(preciseOverlapMode = v) } }
        )
        SettingToggleRow(
            title = "Hide App Labels Globally",
            description = "Remove text labels beneath icons on Home screen and App Drawer for a clean desktop look.",
            checked = settings.hideAppLabels,
            onCheckedChange = { v -> onUpdate { it.copy(hideAppLabels = v) } }
        )
        SettingSliderCard(
            title = "Global Icon Scale",
            description = "Adjust default icon size across home pages and drawer.",
            valueLabel = "${(settings.globalIconScale * 100).toInt()}%",
            value = settings.globalIconScale,
            valueRange = 0.7f..1.45f,
            onValueChange = { v -> onUpdate { it.copy(globalIconScale = v) } }
        )
        SettingSliderCard(
            title = "Landscape Grid Columns (Tablet)",
            description = "Number of invisible snap columns in Xiaomi Pad 6 landscape mode.",
            valueLabel = "${settings.gridColumnsLandscape} cols",
            value = settings.gridColumnsLandscape.toFloat(),
            valueRange = 5f..10f,
            steps = 4,
            onValueChange = { v -> onUpdate { it.copy(gridColumnsLandscape = v.toInt()) } }
        )
        SettingSliderCard(
            title = "Portrait Grid Columns",
            description = "Number of snap columns when holding the tablet vertically.",
            valueLabel = "${settings.gridColumnsPortrait} cols",
            value = settings.gridColumnsPortrait.toFloat(),
            valueRange = 4f..7f,
            steps = 2,
            onValueChange = { v -> onUpdate { it.copy(gridColumnsPortrait = v.toInt()) } }
        )

        SettingSectionHeader("Dock Customization")
        // Live Dock Preview
        Surface(
            color = Color(settings.dockBackgroundArgb).copy(alpha = settings.dockBackgroundAlpha),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
            ) {
                repeat(settings.dockMaxApps.coerceIn(3, 7)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size((settings.dockIconSizeDp * 0.72f).dp)
                            .clip(iconShapeFor(settings.iconShape))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.Filled.Apps, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        SettingSliderCard(
            title = "Dock Capacity (3–7 Apps)",
            description = "Maximum number of quick-launch apps displayed inside the floating tablet dock.",
            valueLabel = "${settings.dockMaxApps} apps",
            value = settings.dockMaxApps.toFloat(),
            valueRange = 3f..7f,
            steps = 3,
            onValueChange = { v -> onUpdate { it.copy(dockMaxApps = v.toInt()) } }
        )
        SettingSliderCard(
            title = "Dock Icon Size",
            description = "Fine-tune icon size inside the floating dock.",
            valueLabel = "${settings.dockIconSizeDp} dp",
            value = settings.dockIconSizeDp.toFloat(),
            valueRange = 42f..68f,
            onValueChange = { v -> onUpdate { it.copy(dockIconSizeDp = v.toInt()) } }
        )
        SettingSliderCard(
            title = "Dock Transparency",
            description = "Adjust frosted dock backdrop opacity.",
            valueLabel = "${(settings.dockBackgroundAlpha * 100).toInt()}%",
            value = settings.dockBackgroundAlpha,
            valueRange = 0.15f..0.96f,
            onValueChange = { v -> onUpdate { it.copy(dockBackgroundAlpha = v) } }
        )
        SettingToggleRow(
            title = "Auto-Hide Dock",
            description = "Collapse dock into a slim bottom bar; tap or swipe up on the pill to reveal.",
            checked = settings.dockAutoHide,
            onCheckedChange = { v -> onUpdate { it.copy(dockAutoHide = v) } }
        )

        SettingSectionHeader("Pages, Wallpapers & Shortcut")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenPages, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Pages, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Manage Pages")
            }
            OutlinedButton(onClick = onOpenWallpapers, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Wallpaper, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Wallpapers")
            }
        }
        SettingToggleRow(
            title = "Floating Settings Shortcut",
            description = "Show an optional quick-access Settings button in the bottom-right corner of Home.",
            checked = settings.showFloatingSettingsShortcut,
            onCheckedChange = { v -> onUpdate { it.copy(showFloatingSettingsShortcut = v) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDrawerSettingsSection(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Live Drawer Background & Blur Preview")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            when (settings.drawerBackgroundMode) {
                DrawerBackgroundMode.WALLPAPER_BLUR -> {
                    Image(
                        painter = painterResource(R.drawable.img_wallpaper_aurora_1796234659680),
                        contentDescription = "Drawer blur preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur((settings.drawerBlurPercent * 0.28f).dp)
                                } else Modifier
                            )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color(0xFF060A14).copy(alpha = 0.45f + settings.drawerBlurPercent / 220f))
                    )
                }
                DrawerBackgroundMode.SOLID -> {
                    Box(Modifier.matchParentSize().background(Color(settings.drawerSolidColorArgb)))
                }
                DrawerBackgroundMode.GRADIENT -> {
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.horizontalGradient(
                                listOf(Color(settings.drawerSolidColorArgb), Color(settings.drawerGradientEndArgb))
                            )
                        )
                    )
                }
                DrawerBackgroundMode.TRANSPARENT -> {
                    Image(
                        painter = painterResource(R.drawable.img_wallpaper_aurora_1796234659680),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                repeat(4) {
                    val iconColor = when {
                        settings.drawerMonochromeIcons -> Color(0xFFBDBDBD)
                        settings.drawerIconTintEnabled -> Color(settings.drawerIconTintArgb)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(iconShapeFor(settings.iconShape))
                            .background(iconColor.copy(alpha = 0.32f))
                            .border(1.dp, iconColor, iconShapeFor(settings.iconShape))
                    ) {
                        Icon(Icons.Filled.Apps, null, tint = iconColor)
                    }
                }
            }
        }

        SettingSectionHeader("Layout & Default Sorting")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DrawerLayoutMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.drawerLayoutMode == mode,
                    onClick = { onUpdate { it.copy(drawerLayoutMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DrawerSortMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.drawerSortMode == mode,
                    onClick = { onUpdate { it.copy(drawerSortMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }

        SettingSectionHeader("Background & Blur")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DrawerBackgroundMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.drawerBackgroundMode == mode,
                    onClick = { onUpdate { it.copy(drawerBackgroundMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }
        SettingSliderCard(
            title = "Drawer Blur Intensity",
            description = "Default 25% balances Xiaomi Pad 6 144Hz fluidity with frosted glass depth.",
            valueLabel = "${settings.drawerBlurPercent}%",
            value = settings.drawerBlurPercent.toFloat(),
            valueRange = 0f..100f,
            onValueChange = { v -> onUpdate { it.copy(drawerBlurPercent = v.toInt()) } }
        )

        SettingSectionHeader("Drawer-Specific Icon Appearance")
        SettingToggleRow(
            title = "Monochrome Drawer Icons",
            description = "Desaturate all app icons inside the app drawer while keeping Home icons colorful.",
            checked = settings.drawerMonochromeIcons,
            onCheckedChange = { v -> onUpdate { it.copy(drawerMonochromeIcons = v) } }
        )
        SettingToggleRow(
            title = "Custom Drawer Icon Tint",
            description = "Apply an independent color tint overlay to app drawer icons.",
            checked = settings.drawerIconTintEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(drawerIconTintEnabled = v) } }
        )
        if (settings.drawerIconTintEnabled) {
            ColorSwatchPicker(
                selectedArgb = settings.drawerIconTintArgb,
                onSelect = { c -> onUpdate { it.copy(drawerIconTintArgb = c) } }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeSettingsSection(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    iconPackManager: IconPackManager,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onImportLocalFont: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Theme & Automatic Switching")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onUpdate { it.copy(themeMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }
        if (settings.themeMode == ThemeMode.AUTO_SCHEDULE) {
            SettingSliderCard(
                title = "Night Theme Start Hour",
                description = "Automatically switch to Dark mode starting at this local hour.",
                valueLabel = "${settings.autoDarkStartHour}:00",
                value = settings.autoDarkStartHour.toFloat(),
                valueRange = 16f..23f,
                steps = 6,
                onValueChange = { v -> onUpdate { it.copy(autoDarkStartHour = v.toInt()) } }
            )
            SettingSliderCard(
                title = "Day Theme Start Hour",
                description = "Automatically return to Light mode at this local morning hour.",
                valueLabel = "${settings.autoDarkEndHour}:00",
                value = settings.autoDarkEndHour.toFloat(),
                valueRange = 5f..10f,
                steps = 4,
                onValueChange = { v -> onUpdate { it.copy(autoDarkEndHour = v.toInt()) } }
            )
        }
        SettingToggleRow(
            title = "Material You Wallpaper Colours",
            description = "Use Android 12+ wallpaper-extracted dynamic color scheme when not in AMOLED/Custom mode.",
            checked = settings.useMaterialYou,
            onCheckedChange = { v -> onUpdate { it.copy(useMaterialYou = v) } }
        )

        SettingSectionHeader("Accent Colour Palette")
        ColorSwatchPicker(
            selectedArgb = settings.customAccentArgb,
            onSelect = { c -> onUpdate { it.copy(customAccentArgb = c) } }
        )

        SettingSectionHeader("Icon Shape")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconShapeType.entries.forEach { shapeType ->
                val selected = settings.iconShape == shapeType
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                        .clickable { onUpdate { it.copy(iconShape = shapeType) } }
                        .padding(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(iconShapeFor(shapeType))
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Apps, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(shapeType.label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        SettingToggleRow(
            title = "Home Screen Icon Tint",
            description = "Apply an independent accent tint to home screen app icons.",
            checked = settings.homeIconTintEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(homeIconTintEnabled = v) } }
        )
        if (settings.homeIconTintEnabled) {
            ColorSwatchPicker(
                selectedArgb = settings.homeIconTintArgb,
                onSelect = { c -> onUpdate { it.copy(homeIconTintArgb = c) } }
            )
        }

        SettingSectionHeader("Installed Android Icon Packs")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (iconPacks.isEmpty()) "No third-party icon packs detected on device"
                else "${iconPacks.size} installed icon pack(s) available",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onRefreshIconPacks) {
                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Scan")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = settings.selectedIconPackPackage.isBlank(),
                onClick = { onUpdate { it.copy(selectedIconPackPackage = "") } },
                label = { Text("System Default Icons") }
            )
            iconPacks.forEach { pack ->
                FilterChip(
                    selected = settings.selectedIconPackPackage == pack.packageName,
                    onClick = { onUpdate { it.copy(selectedIconPackPackage = pack.packageName) } },
                    label = { Text(pack.label) }
                )
            }
        }
        if (settings.selectedIconPackPackage.isNotBlank()) {
            val previews = remember(settings.selectedIconPackPackage) {
                iconPackManager.previewDrawablesForPack(settings.selectedIconPackPackage, 6)
            }
            if (previews.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    previews.forEach { d ->
                        val bmp = remember(d) { drawableToBitmapSafe(d, 96).asImageBitmap() }
                        Image(
                            bitmap = bmp,
                            contentDescription = "Icon pack preview",
                            modifier = Modifier.size(40.dp).clip(iconShapeFor(settings.iconShape))
                        )
                    }
                }
            }
        }

        SettingSectionHeader("Launcher Fonts & Local Import")
        val previewFamily = remember(settings.fontId, settings.customFontPath) {
            resolveLauncherFontFamily(settings.fontId, settings.customFontPath)
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Live Typography Preview — SlatePad 144Hz",
                    fontFamily = previewFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Quick brown fox jumps over 12:45 • Messages • Settings",
                    fontFamily = previewFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BundledFont.entries.filter { it != BundledFont.LOCAL_CUSTOM || settings.customFontPath.isNotBlank() }.forEach { bf ->
                FilterChip(
                    selected = settings.fontId == bf.id,
                    onClick = { onUpdate { it.copy(fontId = bf.id) } },
                    label = { Text(bf.displayName) }
                )
            }
        }
        OutlinedButton(onClick = onImportLocalFont) {
            Icon(Icons.Filled.FontDownload, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import Local .TTF / .OTF Font File")
        }

        SettingSectionHeader("Animations & Motion")
        Text("Page Transition", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PageTransitionType.entries.forEach { pt ->
                FilterChip(
                    selected = settings.pageTransition == pt,
                    onClick = { onUpdate { it.copy(pageTransition = pt) } },
                    label = { Text(pt.label) }
                )
            }
        }
        Text("App Opening Animation", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppOpenAnimationType.entries.forEach { ao ->
                FilterChip(
                    selected = settings.appOpenAnimation == ao,
                    onClick = { onUpdate { it.copy(appOpenAnimation = ao) } },
                    label = { Text(ao.label) }
                )
            }
        }
        Text("Animation Speed", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimationSpeed.entries.forEach { sp ->
                FilterChip(
                    selected = settings.animationSpeed == sp,
                    onClick = { onUpdate { it.copy(animationSpeed = sp) } },
                    label = { Text(sp.label) }
                )
            }
        }
        SettingToggleRow(
            title = "Reduce Motion Accessibility",
            description = "Disable pager transitions, ambient wallpaper motion, and scale reveals.",
            checked = settings.reduceMotion,
            onCheckedChange = { v -> onUpdate { it.copy(reduceMotion = v) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GesturesSettingsSection(
    settings: LauncherSettings,
    installedApps: List<InstalledApp>,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingSectionHeader("Home Screen Gesture Mappings")
        GestureTrigger.entries.forEach { trigger ->
            val currentAction = settings.actionFor(trigger)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(trigger.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        trigger.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GestureAction.entries.forEach { action ->
                            FilterChip(
                                selected = currentAction == action,
                                onClick = { onUpdate { it.withGesture(trigger, action) } },
                                label = { Text(action.label) }
                            )
                        }
                    }
                }
            }
        }

        if (GestureTrigger.entries.any { settings.actionFor(it) == GestureAction.LAUNCH_APP }) {
            SettingSectionHeader("Target App for 'Launch Assigned App' Gesture")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                installedApps.take(18).forEach { app ->
                    FilterChip(
                        selected = settings.gestureLaunchAppPackage == app.packageName,
                        onClick = { onUpdate { it.copy(gestureLaunchAppPackage = app.packageName) } },
                        label = { Text(app.displayLabel) }
                    )
                }
            }
        }
    }
}

@Composable
fun ColorSwatchPicker(
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentColorPresets.forEach { colorLong ->
            val selected = selectedArgb == colorLong
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(colorLong))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(colorLong) }
            )
        }
    }
}
