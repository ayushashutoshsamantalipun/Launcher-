package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity
import com.example.data.model.BackupSelection
import com.example.data.model.BatteryTelemetry
import com.example.data.model.IconPackInfo
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.system.IconPackManager
import com.example.system.LocalBackupPayload
import com.example.viewmodel.SettingsCategory

private data class SearchableSettingIndex(
    val title: String,
    val keywords: String,
    val category: SettingsCategory
)

private val SETTINGS_SEARCH_INDEX = listOf(
    SearchableSettingIndex("Free Placement & Overlap", "grid snap overlap free placement home", SettingsCategory.HOME),
    SearchableSettingIndex("Dock Capacity & Transparency", "dock auto hide icon size transparency", SettingsCategory.HOME),
    SearchableSettingIndex("Hide App Labels", "labels names hide global", SettingsCategory.HOME),
    SearchableSettingIndex("Manage Home Pages & Wallpapers", "pages reorder default wallpaper", SettingsCategory.HOME),
    SearchableSettingIndex("Drawer Blur & Background", "blur solid gradient transparent drawer background", SettingsCategory.APP_DRAWER),
    SearchableSettingIndex("Drawer Sorting & Layout", "grid list smart sort most used alphabetical", SettingsCategory.APP_DRAWER),
    SearchableSettingIndex("Monochrome & Tinted Drawer Icons", "monochrome tint drawer color", SettingsCategory.APP_DRAWER),
    SearchableSettingIndex("Icon Packs & Icon Shapes", "squircle circle teardrop hexagon icon pack", SettingsCategory.CUSTOMIZE),
    SearchableSettingIndex("Themes, AMOLED & Sunrise/Sunset", "dark light amoled custom material you schedule sunrise sunset", SettingsCategory.CUSTOMIZE),
    SearchableSettingIndex("Fonts & Local Font Import", "font typography ttf otf import", SettingsCategory.CUSTOMIZE),
    SearchableSettingIndex("Animations & Reduce Motion", "transition speed cube depth scale reduce motion", SettingsCategory.CUSTOMIZE),
    SearchableSettingIndex("Gestures & Shortcuts", "swipe up down double tap pinch two finger", SettingsCategory.GESTURES),
    SearchableSettingIndex("Hidden Vault & App Lock", "hide lock fingerprint pin biometric privacy", SettingsCategory.PRIVACY),
    SearchableSettingIndex("Local Usage Statistics", "stats tracking smart sort reset", SettingsCategory.PRIVACY),
    SearchableSettingIndex("Weather Widget & Daily Wallpapers", "weather celsius city daily album live icons sound", SettingsCategory.FUN),
    SearchableSettingIndex("Profiles & Local Schedules", "work minimal gaming privacy profile schedule", SettingsCategory.PROFILES),
    SearchableSettingIndex("Local Backup & Selective Restore", "backup restore export json saf", SettingsCategory.ADVANCED),
    SearchableSettingIndex("Default Home Launcher & Performance", "default home battery saver 144hz", SettingsCategory.ADVANCED),
    SearchableSettingIndex("About SlatePad & Device Diagnostics", "version xiaomi pad refresh rate", SettingsCategory.ABOUT)
)

@Composable
fun SettingsScreen(
    initialCategory: SettingsCategory,
    settings: LauncherSettings,
    canUndo: Boolean,
    installedApps: List<InstalledApp>,
    iconPacks: List<IconPackInfo>,
    iconPackManager: IconPackManager,
    profiles: List<ProfileEntity>,
    battery: BatteryTelemetry,
    isDefaultLauncher: Boolean,
    isDeviceSecured: Boolean,
    refreshRateHz: Int,
    inspectedBackup: LocalBackupPayload?,
    onUpdateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUndo: () -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit,
    onSaveAsProfile: (String) -> Unit,
    onOpenPages: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onRefreshIconPacks: () -> Unit,
    onImportLocalFont: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onToggleAppLock: (InstalledApp) -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onResetUsageStats: () -> Unit,
    onConfigureWeatherLocation: () -> Unit,
    onAddDailyAlbumPhotos: () -> Unit,
    onAdvanceDailyNow: () -> Unit,
    onTestSound: () -> Unit,
    onActivateProfile: (ProfileEntity) -> Unit,
    onUpdateProfileSchedule: (ProfileEntity, Boolean, Int, Int) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onExportBackup: (BackupSelection) -> Unit,
    onPickBackupFileToRestore: () -> Unit,
    onConfirmRestore: (BackupSelection) -> Unit,
    onDismissInspectedBackup: () -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var compactShowingDetail by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (compactShowingDetail) {
            compactShowingDetail = false
        } else {
            onCancel()
        }
    }

    val searchMatches = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else SETTINGS_SEARCH_INDEX.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.keywords.contains(q, ignoreCase = true) ||
                it.category.title.contains(q, ignoreCase = true)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Settings Header & Search Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        if (compactShowingDetail) compactShowingDetail = false else onCancel()
                    },
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "SlatePad Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("settings_search_input")
                )
            }

            if (searchQuery.isNotBlank()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(searchMatches) { hit ->
                        ListItem(
                            headlineContent = { Text(hit.title, fontWeight = FontWeight.Medium) },
                            supportingContent = { Text("Category: ${hit.category.title}") },
                            leadingContent = {
                                Icon(categoryIcon(hit.category), null, tint = MaterialTheme.colorScheme.primary)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedCategory = hit.category
                                    compactShowingDetail = true
                                    searchQuery = ""
                                }
                        )
                    }
                    if (searchMatches.isEmpty()) {
                        item {
                            Text(
                                "No settings matched '$searchQuery'",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            } else {
                // Tablet-adaptive 2-pane layout (Expanded >= 720dp shows Category Rail + Detail side by side!)
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isTwoPane = maxWidth >= 700.dp

                    if (isTwoPane) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .width(260.dp)
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                items(SettingsCategory.entries) { cat ->
                                    CategoryTile(
                                        category = cat,
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                SettingsDetailContent(
                                    category = selectedCategory,
                                    settings = settings,
                                    installedApps = installedApps,
                                    iconPacks = iconPacks,
                                    iconPackManager = iconPackManager,
                                    profiles = profiles,
                                    battery = battery,
                                    isDefaultLauncher = isDefaultLauncher,
                                    isDeviceSecured = isDeviceSecured,
                                    refreshRateHz = refreshRateHz,
                                    inspectedBackup = inspectedBackup,
                                    onUpdateDraft = onUpdateDraft,
                                    onOpenPages = onOpenPages,
                                    onOpenWallpapers = onOpenWallpapers,
                                    onRefreshIconPacks = onRefreshIconPacks,
                                    onImportLocalFont = onImportLocalFont,
                                    onOpenHiddenVault = onOpenHiddenVault,
                                    onToggleAppLock = onToggleAppLock,
                                    onOpenSecuritySettings = onOpenSecuritySettings,
                                    onResetUsageStats = onResetUsageStats,
                                    onConfigureWeatherLocation = onConfigureWeatherLocation,
                                    onAddDailyAlbumPhotos = onAddDailyAlbumPhotos,
                                    onAdvanceDailyNow = onAdvanceDailyNow,
                                    onTestSound = onTestSound,
                                    onActivateProfile = onActivateProfile,
                                    onCreateProfile = onSaveAsProfile,
                                    onUpdateProfileSchedule = onUpdateProfileSchedule,
                                    onDeleteProfile = onDeleteProfile,
                                    onRequestDefaultLauncher = onRequestDefaultLauncher,
                                    onExportBackup = onExportBackup,
                                    onPickBackupFileToRestore = onPickBackupFileToRestore,
                                    onConfirmRestore = onConfirmRestore,
                                    onDismissInspectedBackup = onDismissInspectedBackup
                                )
                            }
                        }
                    } else if (!compactShowingDetail) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                        ) {
                            items(SettingsCategory.entries) { cat ->
                                CategoryTile(
                                    category = cat,
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = cat
                                        compactShowingDetail = true
                                    }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            SettingsDetailContent(
                                category = selectedCategory,
                                settings = settings,
                                installedApps = installedApps,
                                iconPacks = iconPacks,
                                iconPackManager = iconPackManager,
                                profiles = profiles,
                                battery = battery,
                                isDefaultLauncher = isDefaultLauncher,
                                isDeviceSecured = isDeviceSecured,
                                refreshRateHz = refreshRateHz,
                                inspectedBackup = inspectedBackup,
                                onUpdateDraft = onUpdateDraft,
                                onOpenPages = onOpenPages,
                                onOpenWallpapers = onOpenWallpapers,
                                onRefreshIconPacks = onRefreshIconPacks,
                                onImportLocalFont = onImportLocalFont,
                                onOpenHiddenVault = onOpenHiddenVault,
                                onToggleAppLock = onToggleAppLock,
                                onOpenSecuritySettings = onOpenSecuritySettings,
                                onResetUsageStats = onResetUsageStats,
                                onConfigureWeatherLocation = onConfigureWeatherLocation,
                                onAddDailyAlbumPhotos = onAddDailyAlbumPhotos,
                                onAdvanceDailyNow = onAdvanceDailyNow,
                                onTestSound = onTestSound,
                                onActivateProfile = onActivateProfile,
                                onCreateProfile = onSaveAsProfile,
                                onUpdateProfileSchedule = onUpdateProfileSchedule,
                                onDeleteProfile = onDeleteProfile,
                                onRequestDefaultLauncher = onRequestDefaultLauncher,
                                onExportBackup = onExportBackup,
                                onPickBackupFileToRestore = onPickBackupFileToRestore,
                                onConfirmRestore = onConfirmRestore,
                                onDismissInspectedBackup = onDismissInspectedBackup
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Sticky Bottom Action Bar: Save to Profile | Undo | Cancel | Apply
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                OutlinedButton(
                    onClick = { showSaveProfileDialog = true },
                    modifier = Modifier.testTag("settings_save_profile_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Profile")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("settings_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo")
                    }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("settings_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onApply,
                        modifier = Modifier.testTag("settings_apply_button")
                    ) {
                        Icon(Icons.Filled.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply")
                    }
                }
            }
        }
    }

    if (showSaveProfileDialog) {
        var profileName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            title = { Text("Save Configuration to Local Profile") },
            text = {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Profile name (e.g. Study, Travel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (profileName.isNotBlank()) {
                        onSaveAsProfile(profileName.trim())
                        showSaveProfileDialog = false
                    }
                }) { Text("Save Profile") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryTile(
    category: SettingsCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                category.title,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        supportingContent = {
            Text(category.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        },
        leadingContent = {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
            }
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("settings_category_${category.name.lowercase()}")
    )
}

private fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.HOME -> Icons.Filled.Home
    SettingsCategory.APP_DRAWER -> Icons.Filled.Apps
    SettingsCategory.CUSTOMIZE -> Icons.Filled.Palette
    SettingsCategory.GESTURES -> Icons.Filled.Gesture
    SettingsCategory.PRIVACY -> Icons.Filled.Security
    SettingsCategory.FUN -> Icons.Filled.AutoAwesome
    SettingsCategory.PROFILES -> Icons.Filled.Person
    SettingsCategory.ADVANCED -> Icons.Filled.Tune
    SettingsCategory.ABOUT -> Icons.Filled.Info
}

@Composable
private fun SettingsDetailContent(
    category: SettingsCategory,
    settings: LauncherSettings,
    installedApps: List<InstalledApp>,
    iconPacks: List<IconPackInfo>,
    iconPackManager: IconPackManager,
    profiles: List<ProfileEntity>,
    battery: BatteryTelemetry,
    isDefaultLauncher: Boolean,
    isDeviceSecured: Boolean,
    refreshRateHz: Int,
    inspectedBackup: LocalBackupPayload?,
    onUpdateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenPages: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onRefreshIconPacks: () -> Unit,
    onImportLocalFont: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onToggleAppLock: (InstalledApp) -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onResetUsageStats: () -> Unit,
    onConfigureWeatherLocation: () -> Unit,
    onAddDailyAlbumPhotos: () -> Unit,
    onAdvanceDailyNow: () -> Unit,
    onTestSound: () -> Unit,
    onActivateProfile: (ProfileEntity) -> Unit,
    onCreateProfile: (String) -> Unit,
    onUpdateProfileSchedule: (ProfileEntity, Boolean, Int, Int) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onExportBackup: (BackupSelection) -> Unit,
    onPickBackupFileToRestore: () -> Unit,
    onConfirmRestore: (BackupSelection) -> Unit,
    onDismissInspectedBackup: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Text(
            text = category.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        when (category) {
            SettingsCategory.HOME -> HomeSettingsSection(
                settings = settings,
                onUpdate = onUpdateDraft,
                onOpenPages = onOpenPages,
                onOpenWallpapers = onOpenWallpapers
            )
            SettingsCategory.APP_DRAWER -> AppDrawerSettingsSection(
                settings = settings,
                onUpdate = onUpdateDraft
            )
            SettingsCategory.CUSTOMIZE -> CustomizeSettingsSection(
                settings = settings,
                iconPacks = iconPacks,
                iconPackManager = iconPackManager,
                onUpdate = onUpdateDraft,
                onRefreshIconPacks = onRefreshIconPacks,
                onImportLocalFont = onImportLocalFont
            )
            SettingsCategory.GESTURES -> GesturesSettingsSection(
                settings = settings,
                installedApps = installedApps,
                onUpdate = onUpdateDraft
            )
            SettingsCategory.PRIVACY -> PrivacySettingsSection(
                settings = settings,
                installedApps = installedApps,
                isDeviceSecured = isDeviceSecured,
                onUpdate = onUpdateDraft,
                onOpenHiddenVault = onOpenHiddenVault,
                onToggleAppLock = onToggleAppLock,
                onOpenSecuritySettings = onOpenSecuritySettings,
                onResetUsageStats = onResetUsageStats
            )
            SettingsCategory.FUN -> FunExtrasSettingsSection(
                settings = settings,
                onUpdate = onUpdateDraft,
                onConfigureWeatherLocation = onConfigureWeatherLocation,
                onAddDailyAlbumPhotos = onAddDailyAlbumPhotos,
                onAdvanceDailyNow = onAdvanceDailyNow,
                onTestSound = onTestSound
            )
            SettingsCategory.PROFILES -> ProfilesSettingsSection(
                profiles = profiles,
                onActivateProfile = onActivateProfile,
                onCreateProfile = onCreateProfile,
                onUpdateSchedule = onUpdateProfileSchedule,
                onDeleteProfile = onDeleteProfile
            )
            SettingsCategory.ADVANCED -> AdvancedSettingsSection(
                settings = settings,
                isDefaultLauncher = isDefaultLauncher,
                inspectedBackup = inspectedBackup,
                onUpdate = onUpdateDraft,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                onExportBackup = onExportBackup,
                onPickBackupFileToRestore = onPickBackupFileToRestore,
                onConfirmRestore = onConfirmRestore,
                onDismissInspectedBackup = onDismissInspectedBackup
            )
            SettingsCategory.ABOUT -> AboutSettingsSection(
                refreshRateHz = refreshRateHz,
                battery = battery,
                installedAppsCount = installedApps.size
            )
        }
    }
}
