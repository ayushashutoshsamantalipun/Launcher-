package com.example.ui.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.example.data.model.BatteryTelemetry
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.system.AvailableWidgetInfo
import com.example.ui.components.AppIconTile
import com.example.ui.components.drawableToBitmapSafe
import com.example.ui.theme.AccentColorPresets

@Composable
fun HomeQuickCustomizeDialog(
    onWidgets: () -> Unit,
    onStickers: () -> Unit,
    onWallpapers: () -> Unit,
    onManagePages: () -> Unit,
    onSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Home Screen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickMenuRow(Icons.Filled.Widgets, "Widgets", "Add Android widgets or Weather card", onWidgets)
                QuickMenuRow(Icons.Filled.EmojiEmotions, "Emoji & Stickers", "Place movable static or animated stickers", onStickers)
                QuickMenuRow(Icons.Filled.Wallpaper, "Wallpapers", "Per-page art, local photos, daily albums", onWallpapers)
                QuickMenuRow(Icons.Filled.Pages, "Manage Pages", "Reorder pages or set default home page", onManagePages)
                QuickMenuRow(Icons.Filled.Settings, "Launcher Settings", "Themes, gestures, dock, privacy, backup", onSettings)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun QuickMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        leadingContent = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    )
}

@Composable
fun AppContextMenuDialog(
    app: InstalledApp,
    homeItem: HomeItemEntity?,
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onLaunchShortcut: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onRename: (String?) -> Unit,
    onResize: (Float, Boolean) -> Unit,
    onToggleHide: () -> Unit,
    onToggleLock: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleBatteryBadge: () -> Unit,
    onSetEmojiAndTag: (String, String) -> Unit,
    onPickLocalIcon: () -> Unit,
    onRestoreOriginalIcon: () -> Unit,
    onAddToHome: () -> Unit,
    onAddToDock: () -> Unit,
    onRemoveFromHome: (() -> Unit)?,
    onAddToFolder: (Long) -> Unit,
    onCreateFolderWithApp: (String) -> Unit
) {
    var subMode by remember { mutableStateOf("MAIN") } // MAIN, RENAME, RESIZE, TAG, FOLDER, CONFIRM_HIDE

    when (subMode) {
        "RENAME" -> {
            var nameText by remember { mutableStateOf(app.displayLabel) }
            AlertDialog(
                onDismissRequest = { subMode = "MAIN" },
                title = { Text("Rename App Locally") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = nameText,
                            onValueChange = { nameText = it },
                            label = { Text("Displayed label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("rename_app_input")
                        )
                        TextButton(
                            onClick = {
                                onRename(null)
                                onDismiss()
                            }
                        ) {
                            Text("Reset to default (${app.originalLabel})")
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onRename(nameText.trim())
                            onDismiss()
                        },
                        modifier = Modifier.testTag("rename_app_save")
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { subMode = "MAIN" }) { Text("Back") }
                }
            )
        }

        "RESIZE" -> {
            var scale by remember { mutableFloatStateOf(app.iconScale) }
            var applyGlobally by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { subMode = "MAIN" },
                title = { Text("Resize Icon") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Scale: ${(scale * 100).toInt()}%")
                        Slider(
                            value = scale,
                            onValueChange = { scale = it },
                            valueRange = 0.7f..1.5f
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = applyGlobally, onCheckedChange = { applyGlobally = it })
                            Text("Apply size globally to all icons")
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onResize(scale, applyGlobally)
                        onDismiss()
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = { subMode = "MAIN" }) { Text("Back") }
                }
            )
        }

        "TAG" -> {
            var emoji by remember { mutableStateOf(app.emojiTag) }
            var labelTag by remember { mutableStateOf(app.labelTag) }
            val presets = listOf("⭐", "🎮", "💼", "🎨", "📚", "💬", "🎵", "🔒", "")
            AlertDialog(
                onDismissRequest = { subMode = "MAIN" },
                title = { Text("Emoji & App Tag") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presets.forEach { e ->
                                FilterChip(
                                    selected = emoji == e,
                                    onClick = { emoji = e },
                                    label = { Text(if (e.isEmpty()) "None" else e) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = labelTag,
                            onValueChange = { labelTag = it },
                            label = { Text("Tag label (e.g. Work, Games)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onSetEmojiAndTag(emoji, labelTag.trim())
                        onDismiss()
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { subMode = "MAIN" }) { Text("Back") }
                }
            )
        }

        "FOLDER" -> {
            var newFolderName by remember { mutableStateOf("Productivity") }
            AlertDialog(
                onDismissRequest = { subMode = "MAIN" },
                title = { Text("Add to Folder") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (folders.isNotEmpty()) {
                            Text("Existing folders", style = MaterialTheme.typography.labelLarge)
                            folders.forEach { f ->
                                ListItem(
                                    headlineContent = { Text(f.name) },
                                    leadingContent = { Icon(Icons.Filled.Folder, null) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onAddToFolder(f.id)
                                            onDismiss()
                                        }
                                )
                            }
                            HorizontalDivider()
                        }
                        Text("Create new folder", style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Folder name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onCreateFolderWithApp(newFolderName.trim())
                        onDismiss()
                    }) { Text("Create Folder") }
                },
                dismissButton = {
                    TextButton(onClick = { subMode = "MAIN" }) { Text("Back") }
                }
            )
        }

        "CONFIRM_HIDE" -> {
            AlertDialog(
                onDismissRequest = { subMode = "MAIN" },
                title = { Text(if (app.isHidden) "Unhide ${app.displayLabel}?" else "Hide ${app.displayLabel}?") },
                text = {
                    Text(
                        if (app.isHidden) {
                            "This app will appear in normal app drawer listings and search again."
                        } else {
                            "Hidden apps will be removed from normal drawer listings and search. Access them via the authenticated Hidden Vault or Privacy settings."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onToggleHide()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("confirm_hide_app_button")
                    ) { Text(if (app.isHidden) "Unhide" else "Hide App") }
                },
                dismissButton = {
                    TextButton(onClick = { subMode = "MAIN" }) { Text("Cancel") }
                }
            )
        }

        else -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Column {
                        Text(app.displayLabel, fontWeight = FontWeight.SemiBold)
                        Text(
                            app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (app.shortcuts.isNotEmpty()) {
                            Text(
                                "App Shortcuts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            app.shortcuts.forEach { sc ->
                                ListItem(
                                    headlineContent = { Text(sc.shortLabel.ifBlank { sc.longLabel }) },
                                    leadingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                                    modifier = Modifier.clickable {
                                        onLaunchShortcut(sc.id)
                                        onDismiss()
                                    }
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }

                        MenuActionRow(Icons.AutoMirrored.Filled.OpenInNew, "Open") { onOpen(); onDismiss() }
                        MenuActionRow(Icons.Filled.Info, "App Info") { onAppInfo(); onDismiss() }
                        MenuActionRow(Icons.Filled.ZoomOutMap, "Resize Icon") { subMode = "RESIZE" }
                        MenuActionRow(Icons.Filled.Edit, "Rename App") { subMode = "RENAME" }
                        MenuActionRow(Icons.Filled.Image, "Edit Icon (Local Image)") { onPickLocalIcon(); onDismiss() }
                        if (!app.customIconUri.isNullOrBlank()) {
                            MenuActionRow(Icons.Filled.Image, "Restore Original Icon") {
                                onRestoreOriginalIcon()
                                onDismiss()
                            }
                        }
                        MenuActionRow(Icons.Filled.CreateNewFolder, "Add to Folder") { subMode = "FOLDER" }
                        MenuActionRow(Icons.Filled.Tag, "Emoji & App Tag") { subMode = "TAG" }
                        MenuActionRow(
                            Icons.Filled.PushPin,
                            if (app.isPinned) "Unpin Favorite" else "Pin Favorite"
                        ) { onTogglePin(); onDismiss() }
                        MenuActionRow(
                            if (app.isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            if (app.isLocked) "Unlock App" else "Lock App (Biometric / PIN)"
                        ) { onToggleLock(); onDismiss() }
                        MenuActionRow(
                            Icons.Filled.BatteryStd,
                            if (app.showBatteryBadge) "Remove Battery Badge" else "Show Battery % Badge"
                        ) { onToggleBatteryBadge(); onDismiss() }
                        MenuActionRow(
                            Icons.Filled.VisibilityOff,
                            if (app.isHidden) "Unhide App" else "Hide App"
                        ) { subMode = "CONFIRM_HIDE" }

                        if (homeItem == null) {
                            MenuActionRow(Icons.Filled.AddHome, "Place on Home Screen") { onAddToHome(); onDismiss() }
                            MenuActionRow(Icons.Filled.Dock, "Pin to Dock") { onAddToDock(); onDismiss() }
                        } else if (onRemoveFromHome != null) {
                            MenuActionRow(
                                Icons.Filled.RemoveCircleOutline,
                                if (homeItem.isDockItem) "Remove from Dock" else "Remove from Home"
                            ) { onRemoveFromHome(); onDismiss() }
                        }
                        MenuActionRow(Icons.Filled.Delete, "Uninstall") { onUninstall(); onDismiss() }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun MenuActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    )
}

@Composable
fun FolderPopupDialog(
    folder: FolderEntity,
    appMap: Map<String, InstalledApp>,
    settings: LauncherSettings,
    battery: BatteryTelemetry,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveApp: (String) -> Unit,
    onUpdateFolder: (FolderEntity) -> Unit
) {
    var editingStyle by remember { mutableStateOf(false) }
    var name by remember(folder) { mutableStateOf(folder.name) }
    var cols by remember(folder) { mutableIntStateOf(folder.gridColumns.coerceIn(2, 5)) }
    var alpha by remember(folder) { mutableFloatStateOf(folder.backgroundAlpha) }
    var colorArgb by remember(folder) { mutableStateOf(folder.backgroundColorArgb) }
    var quickOpen by remember(folder) { mutableStateOf(folder.quickOpenLayout) }

    val members = remember(folder.memberPackagesCsv, appMap) {
        folder.memberPackagesCsv.split(",").mapNotNull { appMap[it] }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(colorArgb).copy(alpha = alpha.coerceIn(0.4f, 0.98f)),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(folder.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { editingStyle = !editingStyle }) {
                    Text(if (editingStyle) "Apps" else "Customize")
                }
            }
        },
        text = {
            if (editingStyle) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Grid Columns: $cols", color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 4, 5).forEach { c ->
                            FilterChip(selected = cols == c, onClick = { cols = c }, label = { Text("${c}x") })
                        }
                    }
                    Text("Background opacity: ${(alpha * 100).toInt()}%", color = Color.White)
                    Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.4f..0.98f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf(0xFF131C31L, 0xFF000000L) + AccentColorPresets.take(4)).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        width = if (colorArgb == c) 2.dp else 1.dp,
                                        color = if (colorArgb == c) Color.White else Color.White.copy(alpha = 0.3f),
                                        shape = CircleShape
                                    )
                                    .clickable { colorArgb = c }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quick-open compact row", color = Color.White)
                        Switch(checked = quickOpen, onCheckedChange = { quickOpen = it })
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (quickOpen) members.size.coerceIn(2, 5) else cols),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    items(members, key = { it.packageName }) { app ->
                        AppIconTile(
                            app = app,
                            iconShape = settings.iconShape,
                            baseIconSize = 50.dp,
                            globalScale = 1.0f,
                            showLabel = true,
                            battery = battery,
                            onClick = {
                                onLaunchApp(app)
                                onDismiss()
                            },
                            onLongClick = { onRemoveApp(app.packageName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (editingStyle) {
                Button(onClick = {
                    onUpdateFolder(
                        folder.copy(
                            name = name.trim().ifBlank { "Folder" },
                            gridColumns = cols,
                            backgroundColorArgb = colorArgb,
                            backgroundAlpha = alpha,
                            quickOpenLayout = quickOpen
                        )
                    )
                    editingStyle = false
                }) { Text("Save Folder") }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
fun WidgetPickerDialog(
    widgets: List<AvailableWidgetInfo>,
    onPickBuiltInWeather: () -> Unit,
    onPickAndroidWidget: (AvailableWidgetInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(widgets, query) {
        if (query.isBlank()) widgets
        else widgets.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Widget") },
        text = {
            Column(modifier = Modifier.heightIn(max = 460.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter installed widgets…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        ListItem(
                            headlineContent = { Text("SlatePad Weather & Clock", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Built-in local Open-Meteo weather & tablet clock") },
                            leadingContent = {
                                Icon(Icons.Filled.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                .clickable(onClick = onPickBuiltInWeather)
                                .testTag("pick_builtin_weather_widget")
                        )
                    }
                    items(filtered, key = { "${it.packageName}/${it.providerInfo.provider.className}" }) { w ->
                        ListItem(
                            headlineContent = { Text(w.label) },
                            supportingContent = { Text("${w.minWidthDp}dp × ${w.minHeightDp}dp • ${w.packageName}") },
                            leadingContent = {
                                val bmp = remember(w.previewDrawable) {
                                    w.previewDrawable?.let { drawableToBitmapSafe(it, 96) }?.asImageBitmap()
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = w.label,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(Icons.Filled.Widgets, null)
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPickAndroidWidget(w) }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerPickerDialog(
    onPickSticker: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var animated by remember { mutableStateOf(true) }
    val stickers = listOf(
        "✨", "🚀", "🎮", "🎧", "🌿", "☕", "🌙", "⚡",
        "🔥", "🎨", "📚", "💻", "🐾", "🪐", "💎", "🧭"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emoji & Stickers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Floating animation")
                    Switch(checked = animated, onCheckedChange = { animated = it })
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stickers.forEach { emoji ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onPickSticker(emoji, animated) }
                        ) {
                            Text(text = emoji, fontSize = 28.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
