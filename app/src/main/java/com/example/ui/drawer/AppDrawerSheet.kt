package com.example.ui.drawer

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HomePageEntity
import com.example.data.model.BatteryTelemetry
import com.example.data.model.DrawerBackgroundMode
import com.example.data.model.DrawerLayoutMode
import com.example.data.model.DrawerSortMode
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.ui.components.AppIconTile
import com.example.ui.components.WallpaperBackdrop
import kotlinx.coroutines.launch

@Composable
fun AppDrawerSheet(
    apps: List<InstalledApp>,
    activePage: HomePageEntity?,
    settings: LauncherSettings,
    battery: BatteryTelemetry,
    focusSearchOnOpen: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (String, String) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onChangeSortMode: (DrawerSortMode) -> Unit,
    onToggleLayoutMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    LaunchedEffect(focusSearchOnOpen) {
        if (focusSearchOnOpen) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val lowPowerMode = settings.batterySaverAutoReduceEffects && battery.isPowerSaveMode
    val blurDp = if (lowPowerMode) 0.dp else (settings.drawerBlurPercent * 0.28f).dp

    // Exclude hidden apps from normal drawer AND normal drawer search
    val visibleApps = remember(apps) { apps.filter { !it.isHidden } }
    val pinnedApps = remember(visibleApps) { visibleApps.filter { it.isPinned } }

    val sortedApps = remember(visibleApps, settings.drawerSortMode, searchQuery) {
        val base = if (searchQuery.isBlank()) {
            visibleApps
        } else {
            val q = searchQuery.trim()
            visibleApps.filter { app ->
                app.displayLabel.contains(q, ignoreCase = true) ||
                    app.originalLabel.contains(q, ignoreCase = true) ||
                    app.labelTag.contains(q, ignoreCase = true) ||
                    app.emojiTag.contains(q, ignoreCase = true) ||
                    app.shortcuts.any { it.shortLabel.contains(q, ignoreCase = true) }
            }
        }
        when (settings.drawerSortMode) {
            DrawerSortMode.ALPHABETICAL -> base.sortedBy { it.displayLabel.lowercase() }
            DrawerSortMode.MOST_USED -> base.sortedByDescending { it.launchCount }
            DrawerSortMode.RECENTLY_OPENED -> base.sortedByDescending { it.lastOpenedMillis }
            DrawerSortMode.RECENTLY_INSTALLED -> base.sortedByDescending { it.firstInstallTime }
            DrawerSortMode.SMART -> base.sortedByDescending { app ->
                val recencyBoost = if (app.lastOpenedMillis > 0L) {
                    val ageHours = ((System.currentTimeMillis() - app.lastOpenedMillis) / 3_600_000.0).coerceAtLeast(1.0)
                    100.0 / ageHours
                } else 0.0
                (app.launchCount * 4.5) + recencyBoost + (if (app.isPinned) 50.0 else 0.0)
            }
        }
    }

    val matchingShortcuts = remember(sortedApps, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else sortedApps.flatMap { app ->
            app.shortcuts.filter {
                it.shortLabel.contains(searchQuery, ignoreCase = true) ||
                    app.displayLabel.contains(searchQuery, ignoreCase = true)
            }.map { app to it }
        }.take(6)
    }

    val drawerTint = if (settings.drawerIconTintEnabled) Color(settings.drawerIconTintArgb) else null
    val alphabet = remember { ('A'..'Z').toList() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_drawer_root")
    ) {
        // Configurable Drawer Background + Real Blur
        when (settings.drawerBackgroundMode) {
            DrawerBackgroundMode.WALLPAPER_BLUR -> {
                WallpaperBackdrop(
                    page = activePage,
                    animatedEnabled = false,
                    pauseForBatterySaver = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.dp) {
                                Modifier.blur(blurDp)
                            } else Modifier
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color(0xFF060A14).copy(
                                alpha = (0.45f + (settings.drawerBlurPercent / 220f)).coerceIn(0.45f, 0.88f)
                            )
                        )
                )
            }
            DrawerBackgroundMode.SOLID -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(settings.drawerSolidColorArgb).copy(alpha = 0.96f))
                )
            }
            DrawerBackgroundMode.GRADIENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(settings.drawerSolidColorArgb).copy(alpha = 0.95f),
                                    Color(settings.drawerGradientEndArgb).copy(alpha = 0.95f)
                                )
                            )
                        )
                )
            }
            DrawerBackgroundMode.TRANSPARENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top Search Bar + Actions (Settings Gear, Hidden Vault, Grid/List, Close)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.home_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.12f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        unfocusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("drawer_search_input")
                )

                IconButton(
                    onClick = onToggleLayoutMode,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("drawer_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (settings.drawerLayoutMode == DrawerLayoutMode.GRID) {
                            Icons.AutoMirrored.Filled.ViewList
                        } else Icons.Filled.GridView,
                        contentDescription = "Toggle grid or list layout",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onOpenHiddenVault,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("drawer_hidden_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = stringResource(R.string.cd_hidden_vault),
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("drawer_settings_gear")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sorting Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(DrawerSortMode.entries) { mode ->
                    FilterChip(
                        selected = settings.drawerSortMode == mode,
                        onClick = { onChangeSortMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            // Search Suggestions & App Shortcuts when typing
            if (searchQuery.isNotBlank() && (matchingShortcuts.isNotEmpty() || sortedApps.isNotEmpty())) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sortedApps.take(4), key = { "sug_${it.packageName}" }) { top ->
                        AssistChip(
                            onClick = { onLaunchApp(top) },
                            label = { Text("Open ${top.displayLabel}", color = Color.White) }
                        )
                    }
                    items(matchingShortcuts, key = { "sc_${it.second.packageName}_${it.second.id}" }) { (app, sc) ->
                        AssistChip(
                            onClick = { onLaunchShortcut(app.packageName, sc.id) },
                            leadingIcon = { Icon(Icons.Filled.Shortcut, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${app.displayLabel}: ${sc.shortLabel}", color = Color.White) }
                        )
                    }
                }
            }

            // Pinned Favorites strip (when not actively filtering)
            if (searchQuery.isBlank() && pinnedApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pinned Favorites",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(pinnedApps, key = { "pin_${it.packageName}" }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = settings.iconShape,
                                    baseIconSize = 48.dp,
                                    globalScale = 1.0f,
                                    showLabel = true,
                                    monochrome = settings.drawerMonochromeIcons,
                                    tintColor = drawerTint,
                                    battery = battery,
                                    batteryBadgeStyle = settings.batteryBadgeStyle,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Drawer App Grid/List + Fast Alphabetical Scroller Rail
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 900.dp -> 8
                    maxWidth >= 640.dp -> 6
                    else -> 4
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (sortedApps.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    } else if (settings.drawerLayoutMode == DrawerLayoutMode.GRID) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(bottom = 24.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            items(sortedApps, key = { it.packageName }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = settings.iconShape,
                                    baseIconSize = 54.dp,
                                    globalScale = settings.globalIconScale,
                                    showLabel = !settings.hideAppLabels,
                                    monochrome = settings.drawerMonochromeIcons,
                                    tintColor = drawerTint,
                                    battery = battery,
                                    batteryBadgeStyle = settings.batteryBadgeStyle,
                                    liveBatteryEffect = settings.liveBatteryIconEffect,
                                    lowPowerFallback = lowPowerMode,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 24.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            items(sortedApps, key = { it.packageName }) { app ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = buildString {
                                                if (app.emojiTag.isNotBlank()) append("${app.emojiTag} ")
                                                append(app.displayLabel)
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            text = buildString {
                                                if (app.labelTag.isNotBlank()) append("${app.labelTag} • ")
                                                append(app.packageName)
                                                if (app.launchCount > 0) append(" • ${app.launchCount} opens")
                                            },
                                            color = Color.White.copy(alpha = 0.65f),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    leadingContent = {
                                        AppIconTile(
                                            app = app,
                                            iconShape = settings.iconShape,
                                            baseIconSize = 44.dp,
                                            globalScale = 1.0f,
                                            showLabel = false,
                                            monochrome = settings.drawerMonochromeIcons,
                                            tintColor = drawerTint,
                                            battery = battery,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                    },
                                    trailingContent = {
                                        if (app.isLocked) {
                                            Icon(
                                                Icons.Filled.Lock,
                                                contentDescription = "Locked",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    colors = ListItemDefaults.colors(
                                        containerColor = Color.White.copy(alpha = 0.06f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onLaunchApp(app) }
                                )
                            }
                        }
                    }

                    // Fast Alphabetical Scroller Rail
                    if (sortedApps.size >= 8 && settings.drawerSortMode == DrawerSortMode.ALPHABETICAL) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(26.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(vertical = 4.dp)
                                .testTag("drawer_alpha_scroller")
                        ) {
                            alphabet.forEach { letter ->
                                Text(
                                    text = letter.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .clickable {
                                            val idx = sortedApps.indexOfFirst {
                                                it.displayLabel.startsWith(letter, ignoreCase = true)
                                            }
                                            if (idx >= 0) {
                                                scope.launch {
                                                    if (settings.drawerLayoutMode == DrawerLayoutMode.GRID) {
                                                        gridState.animateScrollToItem(idx)
                                                    } else {
                                                        listState.animateScrollToItem(idx)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
