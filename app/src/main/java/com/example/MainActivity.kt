package com.example

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HomeItemEntity
import com.example.data.model.BackupSelection
import com.example.data.model.DrawerLayoutMode
import com.example.data.model.InstalledApp
import com.example.data.model.ThemeMode
import com.example.ui.drawer.AppDrawerSheet
import com.example.ui.drawer.HiddenVaultSheet
import com.example.ui.drawer.QuickActionPanel
import com.example.ui.home.AppContextMenuDialog
import com.example.ui.home.FolderPopupDialog
import com.example.ui.home.HomeQuickCustomizeDialog
import com.example.ui.home.HomeScreen
import com.example.ui.home.PageManagerDialog
import com.example.ui.home.StickerPickerDialog
import com.example.ui.home.WallpaperStudioDialog
import com.example.ui.home.WeatherLocationDialog
import com.example.ui.home.WidgetPickerDialog
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.SlatePadTheme
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.LauncherViewModel
import com.example.viewmodel.SettingsCategory

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        viewModel.widgetHost.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDefaultLauncherState()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHost.stopListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SlatePadRoot(
                activity = this,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun SlatePadRoot(
    activity: ComponentActivity,
    viewModel: LauncherViewModel
) {
    val settings by viewModel.effectiveSettings.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndoSettings.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val availableWidgets by viewModel.availableWidgets.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val cityResults by viewModel.cityResults.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val initialSettingsCategory by viewModel.initialSettingsCategory.collectAsStateWithLifecycle()
    val drawerFocusSearch by viewModel.drawerFocusSearch.collectAsStateWithLifecycle()
    val activeFolderId by viewModel.activeFolderId.collectAsStateWithLifecycle()
    val currentPageIndex by viewModel.currentPageIndex.collectAsStateWithLifecycle()
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val torchEnabled by viewModel.torchEnabled.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val inspectedBackup by viewModel.inspectedBackup.collectAsStateWithLifecycle()

    var contextMenuTarget by remember { mutableStateOf<Pair<InstalledApp, HomeItemEntity?>?>(null) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var pendingWallpaperTarget by remember { mutableStateOf<Pair<Long?, Boolean>>(null to false) }
    var pendingBackupExportSelection by remember { mutableStateOf(BackupSelection()) }

    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val activePage = pages.getOrNull(currentPageIndex) ?: pages.firstOrNull()
    val refreshRateHz = remember(activity) { viewModel.hardware.getDisplayRefreshRateHz(activity) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
        viewModel.consumeToast()
    }

    // Native Activity Result Launchers (Zero broad storage permissions!)
    val defaultLauncherActivityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherState()
    }

    val keyguardAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onKeyguardAuthResult(result.resultCode == Activity.RESULT_OK)
    }

    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetConfigureResult(result.resultCode == Activity.RESULT_OK)
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetBindResult(result.resultCode == Activity.RESULT_OK) { cfgIntent ->
            widgetConfigureLauncher.launch(cfgIntent)
        }
    }

    val iconPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onCustomIconImagePicked(uri)
    }

    val wallpaperPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalWallpaperImage(uri, pendingWallpaperTarget.first, pendingWallpaperTarget.second)
        }
    }

    val dailyAlbumPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        viewModel.addImagesToDailyWallpaperAlbum(uris)
    }

    val localFontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onLocalFontPicked(uri)
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri, pendingBackupExportSelection)
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFile(uri)
        }
    }

    val coarseLocationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshWeatherFromDeviceLocation()
        } else {
            viewModel.showToast("Location permission denied; search for a city manually instead")
        }
    }

    SlatePadTheme(
        settings = settings,
        sunriseHour = weather.sunriseHour,
        sunsetHour = weather.sunsetHour
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Core Home Screen Canvas
            HomeScreen(
                pages = pages,
                homeItems = homeItems,
                folders = folders,
                appMap = appMap,
                settings = settings,
                weather = weather,
                battery = battery,
                widgetHost = viewModel.widgetHost,
                onPageChanged = { viewModel.setCurrentPageIndex(it) },
                onGesture = { trigger ->
                    viewModel.handleGesture(trigger, activity) { intent ->
                        keyguardAuthLauncher.launch(intent)
                    }
                },
                onOpenHomeQuickMenu = { viewModel.openOverlay(ActiveOverlay.HOME_QUICK_MENU) },
                onLaunchApp = { app ->
                    viewModel.launchAppWithLockCheck(app, activity) { intent ->
                        keyguardAuthLauncher.launch(intent)
                    }
                },
                onLongPressApp = { app, homeItem -> contextMenuTarget = app to homeItem },
                onOpenFolder = { folderId -> viewModel.openFolder(folderId) },
                onMoveItem = { item, x, y, cols, rows ->
                    viewModel.updateHomeItemPosition(item, x, y, cols, rows)
                },
                onResizeItem = { item, sc, sr, scale ->
                    viewModel.resizeHomeItem(item, sc, sr, scale)
                },
                onRemoveItem = { viewModel.removeHomeItem(it) },
                onRefreshWeather = { viewModel.refreshWeather() },
                onConfigureWeather = { showWeatherDialog = true },
                onExpandDrawer = { viewModel.openOverlay(ActiveOverlay.APP_DRAWER) },
                onOpenSettings = { viewModel.openSettings(SettingsCategory.HOME) },
                onOpenWidgets = { viewModel.openOverlay(ActiveOverlay.WIDGET_PICKER) },
                onOpenWallpapers = { viewModel.openOverlay(ActiveOverlay.WALLPAPER_STUDIO) },
                onOpenPages = { viewModel.openOverlay(ActiveOverlay.PAGE_MANAGER) },
                onOpenProfiles = { viewModel.openSettings(SettingsCategory.PROFILES) }
            )

            // App Drawer Overlay
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.APP_DRAWER,
                enter = fadeIn() + slideInVertically { it / 6 },
                exit = fadeOut() + slideOutVertically { it / 6 }
            ) {
                AppDrawerSheet(
                    apps = installedApps,
                    activePage = activePage,
                    settings = settings,
                    battery = battery,
                    focusSearchOnOpen = drawerFocusSearch,
                    onLaunchApp = { app ->
                        viewModel.launchAppWithLockCheck(app, activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onLaunchShortcut = { pkg, scId ->
                        viewModel.appDiscovery.launchShortcut(pkg, scId)
                    },
                    onLongPressApp = { app -> contextMenuTarget = app to null },
                    onChangeSortMode = { mode ->
                        viewModel.updateSettingsDirectly { it.copy(drawerSortMode = mode) }
                    },
                    onToggleLayoutMode = {
                        viewModel.updateSettingsDirectly {
                            it.copy(
                                drawerLayoutMode = if (it.drawerLayoutMode == DrawerLayoutMode.GRID) {
                                    DrawerLayoutMode.LIST
                                } else DrawerLayoutMode.GRID
                            )
                        }
                    },
                    onOpenSettings = { viewModel.openSettings(SettingsCategory.APP_DRAWER) },
                    onOpenHiddenVault = {
                        viewModel.requestOpenHiddenVault(activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Quick Action Panel Overlay
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.QUICK_PANEL,
                enter = fadeIn() + slideInVertically { -it / 4 },
                exit = fadeOut() + slideOutVertically { -it / 4 }
            ) {
                QuickActionPanel(
                    settings = settings,
                    battery = battery,
                    torchEnabled = torchEnabled,
                    profiles = profiles,
                    pinnedApps = installedApps.filter { it.isPinned && !it.isHidden },
                    onToggleTorch = { viewModel.toggleFlashlight() },
                    onOpenWifi = { viewModel.hardware.openWifiSettings() },
                    onOpenBluetooth = { viewModel.hardware.openBluetoothSettings() },
                    onOpenDisplay = { viewModel.hardware.openDisplaySettings() },
                    onToggleTheme = {
                        val next = if (settings.themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
                        viewModel.updateSettingsDirectly { it.copy(themeMode = next) }
                    },
                    onToggleMute = {
                        viewModel.updateSettingsDirectly { it.copy(soundGlobalMute = !it.soundGlobalMute) }
                    },
                    onScreenshotNotice = {
                        viewModel.showToast("On Android 14 / HyperOS 2, capture screenshots using Volume Down + Power or three-finger swipe.")
                    },
                    onActivateProfile = { viewModel.activateProfile(it) },
                    onLaunchApp = { app ->
                        viewModel.launchAppWithLockCheck(app, activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onOpenSettings = { viewModel.openSettings(SettingsCategory.HOME) },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Hidden Vault Overlay
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.HIDDEN_VAULT,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                HiddenVaultSheet(
                    hiddenApps = installedApps.filter { it.isHidden },
                    settings = settings,
                    battery = battery,
                    onLaunchApp = { app ->
                        viewModel.launchAppWithLockCheck(app, activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onUnhideApp = { app ->
                        viewModel.updateAppCustomization(app.packageName) { it.copy(isHidden = false) }
                        viewModel.showToast("Unhid ${app.displayLabel}")
                    },
                    onLongPressApp = { app -> contextMenuTarget = app to null },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Full Searchable Tablet Settings Overlay
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.SETTINGS,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SettingsScreen(
                    initialCategory = initialSettingsCategory,
                    settings = settings,
                    canUndo = canUndo,
                    installedApps = installedApps,
                    iconPacks = iconPacks,
                    iconPackManager = viewModel.iconPackManager,
                    profiles = profiles,
                    battery = battery,
                    isDefaultLauncher = isDefaultLauncher,
                    isDeviceSecured = viewModel.hardware.isDeviceSecured(),
                    refreshRateHz = refreshRateHz,
                    inspectedBackup = inspectedBackup,
                    onUpdateDraft = { viewModel.updateDraftSettings(it) },
                    onUndo = { viewModel.undoDraftSettings() },
                    onApply = { viewModel.applyDraftSettings(closeAfter = true) },
                    onCancel = { viewModel.cancelDraftSettings() },
                    onSaveAsProfile = { name -> viewModel.saveCurrentConfigAsProfile(name) },
                    onOpenPages = { viewModel.openOverlay(ActiveOverlay.PAGE_MANAGER) },
                    onOpenWallpapers = { viewModel.openOverlay(ActiveOverlay.WALLPAPER_STUDIO) },
                    onRefreshIconPacks = { viewModel.refreshIconPacks() },
                    onImportLocalFont = {
                        localFontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*"))
                    },
                    onOpenHiddenVault = {
                        viewModel.requestOpenHiddenVault(activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onToggleAppLock = { app ->
                        viewModel.updateAppCustomization(app.packageName) { it.copy(isLocked = !it.isLocked) }
                    },
                    onOpenSecuritySettings = { viewModel.hardware.openSecuritySettings() },
                    onResetUsageStats = { viewModel.resetLocalUsageStats() },
                    onConfigureWeatherLocation = { showWeatherDialog = true },
                    onAddDailyAlbumPhotos = {
                        dailyAlbumPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAdvanceDailyNow = { viewModel.advanceDailyWallpaperNow() },
                    onTestSound = {
                        viewModel.hardware.playFeedbackSound(
                            enabled = true,
                            globalMute = false,
                            volume = settings.soundEffectsVolume,
                            isSwish = true
                        )
                    },
                    onActivateProfile = { viewModel.activateProfile(it) },
                    onUpdateProfileSchedule = { p, en, s, e -> viewModel.updateProfileSchedule(p, en, s, e) },
                    onDeleteProfile = { viewModel.deleteProfile(it) },
                    onRequestDefaultLauncher = {
                        defaultLauncherActivityLauncher.launch(viewModel.appDiscovery.buildDefaultLauncherIntent())
                    },
                    onExportBackup = { sel ->
                        pendingBackupExportSelection = sel
                        backupExportLauncher.launch("slatepad_local_backup.json")
                    },
                    onPickBackupFileToRestore = {
                        backupRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onConfirmRestore = { sel -> viewModel.confirmSelectiveRestore(sel) },
                    onDismissInspectedBackup = { viewModel.dismissInspectedBackup() }
                )
            }

            // Home Quick Customize Menu (Long-Press Empty Space)
            if (activeOverlay == ActiveOverlay.HOME_QUICK_MENU) {
                HomeQuickCustomizeDialog(
                    onWidgets = { viewModel.openOverlay(ActiveOverlay.WIDGET_PICKER) },
                    onStickers = { viewModel.openOverlay(ActiveOverlay.STICKER_PICKER) },
                    onWallpapers = { viewModel.openOverlay(ActiveOverlay.WALLPAPER_STUDIO) },
                    onManagePages = { viewModel.openOverlay(ActiveOverlay.PAGE_MANAGER) },
                    onSettings = { viewModel.openSettings(SettingsCategory.HOME) },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Real Android AppWidget Picker
            if (activeOverlay == ActiveOverlay.WIDGET_PICKER) {
                WidgetPickerDialog(
                    widgets = availableWidgets,
                    onPickBuiltInWeather = { viewModel.addWeatherWidgetToCurrentPage() },
                    onPickAndroidWidget = { info ->
                        viewModel.requestAddAndroidWidget(
                            info = info.providerInfo,
                            onLaunchBindIntent = { bindIntent -> widgetBindLauncher.launch(bindIntent) },
                            onLaunchConfigureIntent = { cfgIntent -> widgetConfigureLauncher.launch(cfgIntent) }
                        )
                    },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Emoji & Sticker Picker
            if (activeOverlay == ActiveOverlay.STICKER_PICKER) {
                StickerPickerDialog(
                    onPickSticker = { emoji, animated -> viewModel.addStickerToCurrentPage(emoji, animated) },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Wallpaper Studio (Per-page & Daily Local Albums)
            if (activeOverlay == ActiveOverlay.WALLPAPER_STUDIO) {
                WallpaperStudioDialog(
                    pages = pages,
                    currentPageIndex = currentPageIndex,
                    settings = settings,
                    onApplyWallpaper = { pageId, type, ref, alsoSys ->
                        viewModel.applyWallpaperToPage(pageId, type, ref, alsoSys)
                    },
                    onPickLocalPhoto = { pageId, alsoSys ->
                        pendingWallpaperTarget = pageId to alsoSys
                        wallpaperPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAddDailyAlbumPhotos = {
                        dailyAlbumPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAdvanceDailyNow = { viewModel.advanceDailyWallpaperNow() },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Page Manager
            if (activeOverlay == ActiveOverlay.PAGE_MANAGER) {
                PageManagerDialog(
                    pages = pages,
                    onAddPage = { viewModel.addHomePage() },
                    onDeletePage = { viewModel.deleteHomePage(it) },
                    onSetDefault = { viewModel.setDefaultHomePage(it) },
                    onMovePage = { id, delta -> viewModel.moveHomePage(id, delta) },
                    onEditPageWallpaper = { pageIdx ->
                        viewModel.setCurrentPageIndex(pageIdx)
                        viewModel.openOverlay(ActiveOverlay.WALLPAPER_STUDIO)
                    },
                    onDismiss = { viewModel.closeOverlay() }
                )
            }

            // Folder Popup & Customization Dialog
            val activeFolder = folders.firstOrNull { it.id == activeFolderId }
            if (activeFolder != null) {
                FolderPopupDialog(
                    folder = activeFolder,
                    appMap = appMap,
                    settings = settings,
                    battery = battery,
                    onDismiss = { viewModel.openFolder(null) },
                    onLaunchApp = { app ->
                        viewModel.launchAppWithLockCheck(app, activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onRemoveApp = { pkg -> viewModel.removeAppFromFolder(activeFolder.id, pkg) },
                    onUpdateFolder = { updated -> viewModel.updateFolder(updated) }
                )
            }

            // Long-Press App Context Menu
            val targetPair = contextMenuTarget
            if (targetPair != null) {
                val (app, homeItem) = targetPair
                AppContextMenuDialog(
                    app = app,
                    homeItem = homeItem,
                    folders = folders,
                    onDismiss = { contextMenuTarget = null },
                    onOpen = {
                        viewModel.launchAppWithLockCheck(app, activity) { intent ->
                            keyguardAuthLauncher.launch(intent)
                        }
                    },
                    onLaunchShortcut = { scId -> viewModel.appDiscovery.launchShortcut(app.packageName, scId) },
                    onAppInfo = { viewModel.appDiscovery.openAppInfo(app.packageName) },
                    onUninstall = { viewModel.appDiscovery.requestUninstall(app.packageName) },
                    onRename = { newName ->
                        viewModel.updateAppCustomization(app.packageName) { it.copy(customLabel = newName) }
                    },
                    onResize = { scale, applyGlobally ->
                        if (applyGlobally) {
                            viewModel.setGlobalIconScaleFromApp(scale)
                        } else {
                            viewModel.updateAppCustomization(app.packageName) { it.copy(iconScale = scale) }
                        }
                    },
                    onToggleHide = {
                        viewModel.updateAppCustomization(app.packageName) { it.copy(isHidden = !it.isHidden) }
                    },
                    onToggleLock = {
                        viewModel.updateAppCustomization(app.packageName) { it.copy(isLocked = !it.isLocked) }
                    },
                    onTogglePin = {
                        viewModel.updateAppCustomization(app.packageName) { it.copy(isPinned = !it.isPinned) }
                    },
                    onToggleBatteryBadge = {
                        viewModel.updateAppCustomization(app.packageName) { it.copy(showBatteryBadge = !it.showBatteryBadge) }
                    },
                    onSetEmojiAndTag = { emoji, tag ->
                        viewModel.updateAppCustomization(app.packageName) { it.copy(emojiTag = emoji, labelTag = tag) }
                    },
                    onPickLocalIcon = {
                        viewModel.startPickCustomIconForPackage(app.packageName)
                        iconPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRestoreOriginalIcon = {
                        viewModel.updateAppCustomization(app.packageName) { it.copy(customIconUri = null) }
                    },
                    onAddToHome = {
                        val targetPageId = activePage?.id ?: pages.firstOrNull()?.id ?: 1L
                        viewModel.addAppToHome(app, targetPageId)
                    },
                    onAddToDock = { viewModel.addAppToDock(app) },
                    onRemoveFromHome = homeItem?.let { item -> { viewModel.removeHomeItem(item) } },
                    onAddToFolder = { folderId -> viewModel.addAppToFolder(folderId, app.packageName) },
                    onCreateFolderWithApp = { name -> viewModel.createNewFolderWithApp(app, name) }
                )
            }

            // Weather & Solar Location Dialog
            if (showWeatherDialog) {
                WeatherLocationDialog(
                    currentCity = settings.weatherCityName,
                    cityResults = cityResults,
                    onSearchCity = { viewModel.searchWeatherCities(it) },
                    onSelectCity = { viewModel.selectWeatherCity(it) },
                    onUseDeviceLocation = {
                        if (viewModel.weatherRepo.hasLocationPermission()) {
                            viewModel.refreshWeatherFromDeviceLocation()
                        } else {
                            coarseLocationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    onDismiss = { showWeatherDialog = false }
                )
            }
        }
    }
}
