package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.HomePageEntity
import com.example.data.local.LauncherDatabase
import com.example.data.local.ProfileEntity
import com.example.data.local.SettingsRepository
import com.example.data.model.BackupSelection
import com.example.data.model.BatteryTelemetry
import com.example.data.model.CitySearchResult
import com.example.data.model.GestureAction
import com.example.data.model.GestureTrigger
import com.example.data.model.HomeItemType
import com.example.data.model.IconPackInfo
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.data.model.ThemeMode
import com.example.data.model.WallpaperSourceType
import com.example.data.model.WeatherState
import com.example.system.AppDiscoveryManager
import com.example.system.AvailableWidgetInfo
import com.example.system.IconPackManager
import com.example.system.LocalBackupManager
import com.example.system.LocalBackupPayload
import com.example.system.SystemHardwareManager
import com.example.system.WeatherRepository
import com.example.system.WidgetHostManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ActiveOverlay {
    NONE,
    APP_DRAWER,
    QUICK_PANEL,
    HIDDEN_VAULT,
    SETTINGS,
    WIDGET_PICKER,
    STICKER_PICKER,
    WALLPAPER_STUDIO,
    PAGE_MANAGER,
    HOME_QUICK_MENU
}

enum class SettingsCategory(val title: String, val subtitle: String) {
    HOME("Home", "Free placement, grid, dock, labels, pages"),
    APP_DRAWER("App Drawer", "Layout, blur, background, sorting, tints"),
    CUSTOMIZE("Customize", "Icon packs, shapes, colors, fonts, themes, animations"),
    GESTURES("Gestures", "Swipes, taps, pinch, shortcuts"),
    PRIVACY("Privacy", "Hidden vault, app lock, usage stats"),
    FUN("Fun & Extras", "Weather, live icons, daily wallpapers, sounds"),
    PROFILES("Profiles", "Work, Minimal, Gaming, Privacy & schedules"),
    ADVANCED("Advanced", "Local backup & restore, default launcher, performance"),
    ABOUT("About", "SlatePad build info & Xiaomi Pad 6 diagnostics")
}

data class PendingWidgetBind(
    val appWidgetId: Int,
    val providerInfo: AppWidgetProviderInfo,
    val targetPageId: Long
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val db = LauncherDatabase.getInstance(application)
    private val dao = db.launcherDao()
    val settingsRepo = SettingsRepository(application)
    val iconPackManager = IconPackManager(application)
    val appDiscovery = AppDiscoveryManager(application, iconPackManager)
    val widgetHost = WidgetHostManager(application)
    val hardware = SystemHardwareManager(application)
    val weatherRepo = WeatherRepository(application)
    val backupManager = LocalBackupManager(application, dao, settingsRepo)

    // Persisted Flows
    val savedSettings: StateFlow<LauncherSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    // Draft settings for live preview + Apply / Cancel / Undo inside Settings
    private val _draftSettings = MutableStateFlow<LauncherSettings?>(null)
    private val _undoStack = ArrayDeque<LauncherSettings>()
    private val _canUndoSettings = MutableStateFlow(false)
    val canUndoSettings: StateFlow<Boolean> = _canUndoSettings.asStateFlow()

    val effectiveSettings: StateFlow<LauncherSettings> = combine(savedSettings, _draftSettings) { saved, draft ->
        draft ?: saved
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val pages: StateFlow<List<HomePageEntity>> = dao.observePages()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeItems: StateFlow<List<HomeItemEntity>> = dao.observeHomeItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderEntity>> = dao.observeFolders()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customizations: StateFlow<List<AppCustomizationEntity>> = dao.observeAppCustomizations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profiles: StateFlow<List<ProfileEntity>> = dao.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val battery: StateFlow<BatteryTelemetry> = hardware.observeBatteryTelemetry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BatteryTelemetry())

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val _availableWidgets = MutableStateFlow<List<AvailableWidgetInfo>>(emptyList())
    val availableWidgets: StateFlow<List<AvailableWidgetInfo>> = _availableWidgets.asStateFlow()

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _cityResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val cityResults: StateFlow<List<CitySearchResult>> = _cityResults.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
    val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

    private val _initialSettingsCategory = MutableStateFlow(SettingsCategory.HOME)
    val initialSettingsCategory: StateFlow<SettingsCategory> = _initialSettingsCategory.asStateFlow()

    private val _drawerFocusSearch = MutableStateFlow(false)
    val drawerFocusSearch: StateFlow<Boolean> = _drawerFocusSearch.asStateFlow()

    private val _activeFolderId = MutableStateFlow<Long?>(null)
    val activeFolderId: StateFlow<Long?> = _activeFolderId.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _inspectedBackup = MutableStateFlow<LocalBackupPayload?>(null)
    val inspectedBackup: StateFlow<LocalBackupPayload?> = _inspectedBackup.asStateFlow()

    private val _pendingIconPickPackage = MutableStateFlow<String?>(null)
    val pendingIconPickPackage: StateFlow<String?> = _pendingIconPickPackage.asStateFlow()

    private var pendingWidgetBind: PendingWidgetBind? = null
    private var pendingAuthAction: (() -> Unit)? = null

    // Tracks unlocked timestamps for locked apps (local-only in-memory relock window)
    private val unlockedAppsUntil = HashMap<String, Long>()

    init {
        viewModelScope.launch {
            seedInitialLocalDataIfEmpty()
            refreshDefaultLauncherState()
            refreshIconPacks()
            refreshWeather()
            checkScheduledProfileAndDailyWallpaper()
        }

        // Reload installed apps whenever customizations, active icon pack, or package list changes
        viewModelScope.launch {
            combine(customizations, effectiveSettings) { customList, settings ->
                customList.associateBy { it.packageName } to settings.selectedIconPackPackage
            }.collect { (customMap, packPkg) ->
                _installedApps.value = appDiscovery.loadInstalledApps(customMap, packPkg)
            }
        }

        viewModelScope.launch {
            appDiscovery.observePackageChanges().collect {
                reloadInstalledApps()
            }
        }
    }

    private suspend fun seedInitialLocalDataIfEmpty() {
        val existingPages = dao.getPagesOnce()
        if (existingPages.isEmpty()) {
            val page1Id = dao.insertPage(
                HomePageEntity(
                    pageIndex = 0,
                    isDefault = true,
                    wallpaperType = WallpaperSourceType.CURATED_AURORA.name
                )
            )
            val page2Id = dao.insertPage(
                HomePageEntity(
                    pageIndex = 1,
                    isDefault = false,
                    wallpaperType = WallpaperSourceType.CURATED_DUNES.name
                )
            )
            // Add built-in Weather & Clock widget on Page 1 top-left
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = page1Id,
                    itemType = HomeItemType.WEATHER_WIDGET.name,
                    label = "Weather",
                    gridCol = 0,
                    gridRow = 0,
                    freeXFraction = 0.04f,
                    freeYFraction = 0.04f,
                    spanCols = 3,
                    spanRows = 2
                )
            )

            // Seed real discovered installed apps onto Home Page 1 & Dock
            val apps = appDiscovery.loadInstalledApps(emptyMap(), "")
            apps.take(5).forEachIndexed { idx, app ->
                dao.insertHomeItem(
                    HomeItemEntity(
                        pageId = page1Id,
                        itemType = HomeItemType.APP.name,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.displayLabel,
                        isDockItem = true,
                        dockOrder = idx
                    )
                )
            }
            apps.drop(5).take(6).forEachIndexed { idx, app ->
                val col = (idx % 4) + 3
                val row = idx / 4
                dao.insertHomeItem(
                    HomeItemEntity(
                        pageId = page1Id,
                        itemType = HomeItemType.APP.name,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.displayLabel,
                        gridCol = col,
                        gridRow = row,
                        freeXFraction = 0.45f + (idx % 3) * 0.16f,
                        freeYFraction = 0.08f + (idx / 3) * 0.22f
                    )
                )
            }
            // Add one friendly welcome sticker on page 2
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = page2Id,
                    itemType = HomeItemType.STICKER.name,
                    stickerEmoji = "✨",
                    stickerAnimated = true,
                    label = "Sticker",
                    gridCol = 1,
                    gridRow = 1,
                    freeXFraction = 0.12f,
                    freeYFraction = 0.14f,
                    iconScale = 1.25f
                )
            )
        }

        if (dao.getProfilesOnce().isEmpty()) {
            val base = settingsRepo.getSettingsOnce()
            val presets = listOf(
                ProfileEntity(
                    name = "Work",
                    presetType = "WORK",
                    settingsJson = settingsRepo.toJson(
                        base.copy(
                            themeMode = ThemeMode.LIGHT,
                            hideAppLabels = false,
                            dockAutoHide = false,
                            customAccentArgb = 0xFF0891B2
                        )
                    ),
                    scheduleEnabled = false,
                    scheduleStartHour = 9,
                    scheduleEndHour = 17,
                    isActive = false
                ),
                ProfileEntity(
                    name = "Minimal",
                    presetType = "MINIMAL",
                    settingsJson = settingsRepo.toJson(
                        base.copy(
                            themeMode = ThemeMode.AMOLED,
                            hideAppLabels = true,
                            dockAutoHide = true,
                            drawerMonochromeIcons = true,
                            customAccentArgb = 0xFF94A3B8
                        )
                    ),
                    isActive = false
                ),
                ProfileEntity(
                    name = "Gaming",
                    presetType = "GAMING",
                    settingsJson = settingsRepo.toJson(
                        base.copy(
                            themeMode = ThemeMode.DARK,
                            customAccentArgb = 0xFFF59E0B,
                            liveBatteryIconEffect = true
                        )
                    ),
                    isActive = false
                ),
                ProfileEntity(
                    name = "Privacy",
                    presetType = "PRIVACY",
                    settingsJson = settingsRepo.toJson(
                        base.copy(
                            themeMode = ThemeMode.AMOLED,
                            requireAuthForHiddenVault = true,
                            appLockRelockMinutes = 1,
                            trackLocalUsageStats = false,
                            customAccentArgb = 0xFF34D399
                        )
                    ),
                    isActive = false
                )
            )
            dao.insertProfiles(presets)
        }
    }

    fun reloadInstalledApps() {
        viewModelScope.launch {
            val customMap = customizations.value.associateBy { it.packageName }
            _installedApps.value = appDiscovery.loadInstalledApps(
                customMap,
                effectiveSettings.value.selectedIconPackPackage
            )
        }
    }

    fun refreshDefaultLauncherState() {
        _isDefaultLauncher.value = appDiscovery.isDefaultHomeLauncher()
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            _iconPacks.value = iconPackManager.discoverIconPacks()
        }
    }

    fun refreshAvailableWidgets() {
        viewModelScope.launch {
            _availableWidgets.value = widgetHost.loadAvailableWidgets()
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun setCurrentPageIndex(index: Int) {
        _currentPageIndex.value = index.coerceAtLeast(0)
    }

    fun openOverlay(overlay: ActiveOverlay, focusSearch: Boolean = false) {
        _drawerFocusSearch.value = focusSearch
        if (overlay == ActiveOverlay.WIDGET_PICKER) {
            refreshAvailableWidgets()
        }
        if (overlay == ActiveOverlay.SETTINGS) {
            beginSettingsSession(SettingsCategory.HOME)
            return
        }
        _activeOverlay.value = overlay
    }

    fun openSettings(category: SettingsCategory = SettingsCategory.HOME) {
        beginSettingsSession(category)
    }

    private fun beginSettingsSession(category: SettingsCategory) {
        _initialSettingsCategory.value = category
        _undoStack.clear()
        _canUndoSettings.value = false
        _draftSettings.value = savedSettings.value
        _activeOverlay.value = ActiveOverlay.SETTINGS
    }

    fun updateDraftSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val current = _draftSettings.value ?: savedSettings.value
        val next = transform(current)
        if (next != current) {
            _undoStack.addLast(current)
            if (_undoStack.size > 30) _undoStack.removeFirst()
            _canUndoSettings.value = _undoStack.isNotEmpty()
            _draftSettings.value = next
        }
    }

    fun undoDraftSettings() {
        val prev = _undoStack.removeLastOrNull() ?: return
        _draftSettings.value = prev
        _canUndoSettings.value = _undoStack.isNotEmpty()
    }

    fun applyDraftSettings(closeAfter: Boolean = false) {
        val draft = _draftSettings.value ?: return
        viewModelScope.launch {
            settingsRepo.saveSettings(draft)
            _undoStack.clear()
            _canUndoSettings.value = false
            if (closeAfter) {
                _draftSettings.value = null
                _activeOverlay.value = ActiveOverlay.NONE
            }
            showToast("Settings applied locally")
        }
    }

    fun cancelDraftSettings() {
        _draftSettings.value = null
        _undoStack.clear()
        _canUndoSettings.value = false
        _activeOverlay.value = ActiveOverlay.NONE
    }

    fun updateSettingsDirectly(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            val updated = transform(savedSettings.value)
            settingsRepo.saveSettings(updated)
            if (_draftSettings.value != null) {
                _draftSettings.value = updated
            }
        }
    }

    fun closeOverlay() {
        if (_activeOverlay.value == ActiveOverlay.SETTINGS) {
            cancelDraftSettings()
        } else {
            _activeOverlay.value = ActiveOverlay.NONE
            _drawerFocusSearch.value = false
        }
    }

    fun openFolder(folderId: Long?) {
        _activeFolderId.value = folderId
    }

    // Gesture Dispatcher
    fun handleGesture(
        trigger: GestureTrigger,
        activity: Activity?,
        onKeyguardFallback: (Intent) -> Unit
    ) {
        val settings = effectiveSettings.value
        val action = settings.actionFor(trigger)
        if (action == GestureAction.NONE) return
        hardware.playFeedbackSound(
            enabled = settings.soundEffectsEnabled,
            globalMute = settings.soundGlobalMute,
            volume = settings.soundEffectsVolume,
            isSwish = trigger == GestureTrigger.SWIPE_UP || trigger == GestureTrigger.SWIPE_DOWN
        )
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> openOverlay(ActiveOverlay.APP_DRAWER, focusSearch = false)
            GestureAction.OPEN_SEARCH -> openOverlay(ActiveOverlay.APP_DRAWER, focusSearch = true)
            GestureAction.OPEN_QUICK_PANEL -> openOverlay(ActiveOverlay.QUICK_PANEL)
            GestureAction.OPEN_SETTINGS -> openSettings(SettingsCategory.HOME)
            GestureAction.OPEN_PAGE_MANAGER -> openOverlay(ActiveOverlay.PAGE_MANAGER)
            GestureAction.OPEN_HIDDEN_VAULT -> requestOpenHiddenVault(activity, onKeyguardFallback)
            GestureAction.TOGGLE_THEME -> {
                val nextMode = if (settings.themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
                updateSettingsDirectly { it.copy(themeMode = nextMode) }
                showToast("Switched theme to ${nextMode.label}")
            }
            GestureAction.OPEN_ASSISTANT -> {
                if (!hardware.openAssistant()) {
                    showToast("No device assistant installed")
                }
            }
            GestureAction.OPEN_QUICK_SETTINGS -> {
                if (!hardware.expandSystemQuickSettings()) {
                    openOverlay(ActiveOverlay.QUICK_PANEL)
                    showToast("System shade restricted by Android 14; opened SlatePad Quick Panel")
                }
            }
            GestureAction.LOCK_SCREEN -> {
                showToast("Android restricts non-admin apps from locking screen directly; use power key or accessibility lock.")
            }
            GestureAction.LAUNCH_APP -> {
                val pkg = settings.gestureLaunchAppPackage
                val app = _installedApps.value.firstOrNull { it.packageName == pkg }
                if (app != null) {
                    launchAppWithLockCheck(app, activity, onKeyguardFallback)
                } else {
                    showToast("Assign a target app in Settings > Gestures")
                }
            }
        }
    }

    // Biometric / Keyguard Authentication Flows
    fun requestOpenHiddenVault(activity: Activity?, onKeyguardFallback: (Intent) -> Unit) {
        val settings = effectiveSettings.value
        if (!settings.requireAuthForHiddenVault) {
            _activeOverlay.value = ActiveOverlay.HIDDEN_VAULT
            return
        }
        if (!hardware.isDeviceSecured()) {
            showToast("Device has no screen lock set; opening Hidden Vault (set a PIN/fingerprint in Android Settings to protect it).")
            _activeOverlay.value = ActiveOverlay.HIDDEN_VAULT
            return
        }
        pendingAuthAction = { _activeOverlay.value = ActiveOverlay.HIDDEN_VAULT }
        hardware.authenticateUser(
            activity = activity,
            title = "Unlock Hidden Vault",
            subtitle = "Authenticate to access hidden apps on this device",
            onAuthenticated = {
                pendingAuthAction = null
                _activeOverlay.value = ActiveOverlay.HIDDEN_VAULT
            },
            onError = { msg ->
                pendingAuthAction = null
                showToast(msg)
            },
            onLaunchKeyguardFallback = onKeyguardFallback
        )
    }

    fun onKeyguardAuthResult(succeeded: Boolean) {
        val action = pendingAuthAction
        pendingAuthAction = null
        if (succeeded) {
            action?.invoke()
        } else {
            showToast("Authentication canceled")
        }
    }

    fun launchAppWithLockCheck(
        app: InstalledApp,
        activity: Activity?,
        onKeyguardFallback: (Intent) -> Unit
    ) {
        val settings = effectiveSettings.value
        val now = System.currentTimeMillis()
        val unlockedUntil = unlockedAppsUntil[app.packageName] ?: 0L
        val needsAuth = app.isLocked && now > unlockedUntil && hardware.isDeviceSecured()

        if (needsAuth) {
            pendingAuthAction = {
                unlockedAppsUntil[app.packageName] =
                    System.currentTimeMillis() + (settings.appLockRelockMinutes.coerceAtLeast(1) * 60_000L)
                performLaunchApp(app, activity)
            }
            hardware.authenticateUser(
                activity = activity,
                title = "Unlock ${app.displayLabel}",
                subtitle = "Confirm fingerprint or PIN to open locked app",
                onAuthenticated = {
                    val run = pendingAuthAction
                    pendingAuthAction = null
                    run?.invoke()
                },
                onError = { msg ->
                    pendingAuthAction = null
                    showToast(msg)
                },
                onLaunchKeyguardFallback = onKeyguardFallback
            )
        } else {
            performLaunchApp(app, activity)
        }
    }

    private fun performLaunchApp(app: InstalledApp, activity: Activity?) {
        val settings = effectiveSettings.value
        hardware.playFeedbackSound(
            enabled = settings.soundEffectsEnabled,
            globalMute = settings.soundGlobalMute,
            volume = settings.soundEffectsVolume,
            isSwish = false
        )
        val launched = appDiscovery.launchApp(
            activity = activity,
            packageName = app.packageName,
            activityName = app.activityName,
            animationType = settings.appOpenAnimation,
            reduceMotion = settings.reduceMotion ||
                (settings.batterySaverAutoReduceEffects && battery.value.isPowerSaveMode)
        )
        if (!launched) {
            showToast("Unable to launch ${app.displayLabel}")
            return
        }
        if (settings.trackLocalUsageStats) {
            viewModelScope.launch {
                val existing = dao.getAppCustomization(app.packageName) ?: AppCustomizationEntity(app.packageName)
                dao.upsertAppCustomization(
                    existing.copy(
                        launchCount = existing.launchCount + 1,
                        lastOpenedMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // Home Screen Item & Placement Mutations
    fun addAppToHome(app: InstalledApp, pageId: Long) {
        viewModelScope.launch {
            val existing = homeItems.value.filter { it.pageId == pageId && !it.isDockItem }
            val slot = existing.size
            val col = slot % effectiveSettings.value.gridColumnsLandscape.coerceAtLeast(4)
            val row = (slot / effectiveSettings.value.gridColumnsLandscape.coerceAtLeast(4)).coerceAtMost(4)
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = pageId,
                    itemType = HomeItemType.APP.name,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.displayLabel,
                    gridCol = col,
                    gridRow = row,
                    freeXFraction = (0.08f + (col * 0.12f)).coerceIn(0.02f, 0.85f),
                    freeYFraction = (0.08f + (row * 0.18f)).coerceIn(0.02f, 0.78f)
                )
            )
            showToast("Added ${app.displayLabel} to Home")
        }
    }

    fun addAppToDock(app: InstalledApp) {
        viewModelScope.launch {
            val dockItems = homeItems.value.filter { it.isDockItem }
            val maxDock = effectiveSettings.value.dockMaxApps.coerceIn(3, 7)
            if (dockItems.any { it.packageName == app.packageName }) {
                showToast("${app.displayLabel} is already in the dock")
                return@launch
            }
            if (dockItems.size >= maxDock) {
                showToast("Dock is full ($maxDock apps). Remove one or increase dock size in Settings.")
                return@launch
            }
            val firstPageId = pages.value.firstOrNull()?.id ?: 1L
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = firstPageId,
                    itemType = HomeItemType.APP.name,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.displayLabel,
                    isDockItem = true,
                    dockOrder = dockItems.size
                )
            )
            showToast("Added ${app.displayLabel} to Dock")
        }
    }

    fun removeHomeItem(item: HomeItemEntity) {
        viewModelScope.launch {
            if (item.itemType == HomeItemType.WIDGET.name && item.appWidgetId >= 0) {
                widgetHost.deleteWidgetId(item.appWidgetId)
            }
            dao.deleteHomeItem(item.id)
        }
    }

    fun updateHomeItemPosition(
        item: HomeItemEntity,
        newFreeX: Float,
        newFreeY: Float,
        gridCols: Int,
        gridRows: Int
    ) {
        viewModelScope.launch {
            val settings = effectiveSettings.value
            val clampedX = newFreeX.coerceIn(0.01f, 0.90f)
            val clampedY = newFreeY.coerceIn(0.01f, 0.84f)
            val col = (clampedX * gridCols).toInt().coerceIn(0, (gridCols - 1).coerceAtLeast(0))
            val row = (clampedY * gridRows).toInt().coerceIn(0, (gridRows - 1).coerceAtLeast(0))

            // Snap to invisible grid cells unless precise overlap mode is active
            val finalX = if (settings.freePlacementEnabled && settings.preciseOverlapMode) {
                clampedX
            } else {
                (col.toFloat() / gridCols.coerceAtLeast(1)) + 0.01f
            }
            val finalY = if (settings.freePlacementEnabled && settings.preciseOverlapMode) {
                clampedY
            } else {
                (row.toFloat() / gridRows.coerceAtLeast(1)) + 0.01f
            }

            // Check if user dragged an APP directly onto another APP or FOLDER on the same page -> Create/Add Folder!
            if (item.itemType == HomeItemType.APP.name && !settings.preciseOverlapMode) {
                val target = homeItems.value.firstOrNull { other ->
                    other.id != item.id &&
                        other.pageId == item.pageId &&
                        !other.isDockItem &&
                        (other.itemType == HomeItemType.APP.name || other.itemType == HomeItemType.FOLDER.name) &&
                        other.gridCol == col &&
                        other.gridRow == row
                }
                if (target != null) {
                    if (target.itemType == HomeItemType.APP.name) {
                        val folderId = dao.insertFolder(
                            FolderEntity(
                                name = "Folder",
                                memberPackagesCsv = listOf(target.packageName, item.packageName)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(",")
                            )
                        )
                        dao.updateHomeItem(
                            target.copy(
                                itemType = HomeItemType.FOLDER.name,
                                folderId = folderId,
                                packageName = "",
                                label = "Folder"
                            )
                        )
                        dao.deleteHomeItem(item.id)
                        showToast("Created folder")
                        return@launch
                    } else if (target.itemType == HomeItemType.FOLDER.name) {
                        val folder = folders.value.firstOrNull { it.id == target.folderId }
                        if (folder != null) {
                            val members = folder.memberPackagesCsv
                                .split(",")
                                .filter { it.isNotBlank() }
                                .toMutableList()
                            if (!members.contains(item.packageName)) {
                                members.add(item.packageName)
                                dao.updateFolder(folder.copy(memberPackagesCsv = members.joinToString(",")))
                            }
                            dao.deleteHomeItem(item.id)
                            showToast("Added to ${folder.name}")
                            return@launch
                        }
                    }
                }
            }

            dao.updateHomeItem(
                item.copy(
                    gridCol = col,
                    gridRow = row,
                    freeXFraction = finalX,
                    freeYFraction = finalY
                )
            )
        }
    }

    fun resizeHomeItem(item: HomeItemEntity, spanCols: Int, spanRows: Int, iconScale: Float) {
        viewModelScope.launch {
            dao.updateHomeItem(
                item.copy(
                    spanCols = spanCols.coerceIn(1, 6),
                    spanRows = spanRows.coerceIn(1, 4),
                    iconScale = iconScale.coerceIn(0.65f, 1.65f)
                )
            )
        }
    }

    fun addStickerToCurrentPage(emoji: String, animated: Boolean) {
        val pageId = pages.value.getOrNull(_currentPageIndex.value)?.id ?: pages.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = pageId,
                    itemType = HomeItemType.STICKER.name,
                    stickerEmoji = emoji,
                    stickerAnimated = animated,
                    label = "Sticker",
                    gridCol = 2,
                    gridRow = 1,
                    freeXFraction = 0.28f,
                    freeYFraction = 0.25f,
                    iconScale = 1.35f
                )
            )
            _activeOverlay.value = ActiveOverlay.NONE
            showToast("Added sticker to home screen")
        }
    }

    fun addWeatherWidgetToCurrentPage() {
        val pageId = pages.value.getOrNull(_currentPageIndex.value)?.id ?: pages.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = pageId,
                    itemType = HomeItemType.WEATHER_WIDGET.name,
                    label = "Weather",
                    gridCol = 0,
                    gridRow = 0,
                    freeXFraction = 0.05f,
                    freeYFraction = 0.05f,
                    spanCols = 3,
                    spanRows = 2
                )
            )
            _activeOverlay.value = ActiveOverlay.NONE
            refreshWeather()
            showToast("Added Weather Widget")
        }
    }

    // Real Android AppWidget Bind & Configure Flow
    fun requestAddAndroidWidget(
        info: AppWidgetProviderInfo,
        onLaunchBindIntent: (Intent) -> Unit,
        onLaunchConfigureIntent: (Intent) -> Unit
    ) {
        val pageId = pages.value.getOrNull(_currentPageIndex.value)?.id ?: pages.value.firstOrNull()?.id ?: return
        val widgetId = widgetHost.allocateWidgetId()
        pendingWidgetBind = PendingWidgetBind(widgetId, info, pageId)
        if (widgetHost.tryBindWidget(widgetId, info)) {
            val configIntent = widgetHost.createConfigureIntentIfNeeded(widgetId, info)
            if (configIntent != null) {
                onLaunchConfigureIntent(configIntent)
            } else {
                completePendingWidgetAdd()
            }
        } else {
            onLaunchBindIntent(widgetHost.createBindIntent(widgetId, info))
        }
    }

    fun onWidgetBindResult(ok: Boolean, onLaunchConfigureIntent: (Intent) -> Unit) {
        val pending = pendingWidgetBind ?: return
        if (!ok) {
            widgetHost.deleteWidgetId(pending.appWidgetId)
            pendingWidgetBind = null
            showToast("Widget permission denied")
            return
        }
        val configIntent = widgetHost.createConfigureIntentIfNeeded(pending.appWidgetId, pending.providerInfo)
        if (configIntent != null) {
            onLaunchConfigureIntent(configIntent)
        } else {
            completePendingWidgetAdd()
        }
    }

    fun onWidgetConfigureResult(ok: Boolean) {
        val pending = pendingWidgetBind ?: return
        if (!ok) {
            widgetHost.deleteWidgetId(pending.appWidgetId)
            pendingWidgetBind = null
            return
        }
        completePendingWidgetAdd()
    }

    private fun completePendingWidgetAdd() {
        val pending = pendingWidgetBind ?: return
        pendingWidgetBind = null
        viewModelScope.launch {
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = pending.targetPageId,
                    itemType = HomeItemType.WIDGET.name,
                    appWidgetId = pending.appWidgetId,
                    packageName = pending.providerInfo.provider.packageName,
                    label = pending.providerInfo.provider.shortClassName,
                    gridCol = 0,
                    gridRow = 2,
                    freeXFraction = 0.08f,
                    freeYFraction = 0.42f,
                    spanCols = 3,
                    spanRows = 2
                )
            )
            _activeOverlay.value = ActiveOverlay.NONE
            showToast("Widget added to home screen")
        }
    }

    // Folder Management
    fun addAppToFolder(folderId: Long, packageName: String) {
        viewModelScope.launch {
            val folder = folders.value.firstOrNull { it.id == folderId } ?: return@launch
            val members = folder.memberPackagesCsv.split(",").filter { it.isNotBlank() }.toMutableList()
            if (!members.contains(packageName)) {
                members.add(packageName)
                dao.updateFolder(folder.copy(memberPackagesCsv = members.joinToString(",")))
                showToast("Added to ${folder.name}")
            }
        }
    }

    fun createNewFolderWithApp(app: InstalledApp, folderName: String) {
        val pageId = pages.value.getOrNull(_currentPageIndex.value)?.id ?: pages.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            val folderId = dao.insertFolder(
                FolderEntity(
                    name = folderName.ifBlank { "Folder" },
                    memberPackagesCsv = app.packageName
                )
            )
            dao.insertHomeItem(
                HomeItemEntity(
                    pageId = pageId,
                    itemType = HomeItemType.FOLDER.name,
                    folderId = folderId,
                    label = folderName.ifBlank { "Folder" },
                    gridCol = 1,
                    gridRow = 1,
                    freeXFraction = 0.25f,
                    freeYFraction = 0.22f
                )
            )
            showToast("Created folder $folderName")
        }
    }

    fun updateFolder(folder: FolderEntity) {
        viewModelScope.launch {
            dao.updateFolder(folder)
            homeItems.value.filter { it.folderId == folder.id }.forEach { item ->
                dao.updateHomeItem(item.copy(label = folder.name))
            }
        }
    }

    fun removeAppFromFolder(folderId: Long, packageName: String) {
        viewModelScope.launch {
            val folder = folders.value.firstOrNull { it.id == folderId } ?: return@launch
            val remaining = folder.memberPackagesCsv.split(",")
                .filter { it.isNotBlank() && it != packageName }
            if (remaining.isEmpty()) {
                dao.deleteFolder(folderId)
                homeItems.value.filter { it.folderId == folderId }.forEach { dao.deleteHomeItem(it.id) }
                _activeFolderId.value = null
            } else {
                dao.updateFolder(folder.copy(memberPackagesCsv = remaining.joinToString(",")))
            }
        }
    }

    // Per-App Customizations (Rename, Resize, Hide, Lock, Pin, Tags, Battery Badge, Icon)
    fun updateAppCustomization(
        packageName: String,
        transform: (AppCustomizationEntity) -> AppCustomizationEntity
    ) {
        viewModelScope.launch {
            val existing = dao.getAppCustomization(packageName) ?: AppCustomizationEntity(packageName)
            dao.upsertAppCustomization(transform(existing))
        }
    }

    fun setGlobalIconScaleFromApp(scale: Float) {
        updateSettingsDirectly { it.copy(globalIconScale = scale.coerceIn(0.7f, 1.5f)) }
    }

    fun startPickCustomIconForPackage(packageName: String) {
        _pendingIconPickPackage.value = packageName
    }

    fun onCustomIconImagePicked(uri: Uri?) {
        val pkg = _pendingIconPickPackage.value ?: return
        _pendingIconPickPackage.value = null
        if (uri == null) return
        viewModelScope.launch {
            val savedUri = iconPackManager.copyLocalImageToInternal(uri, "icon_$pkg")
            if (savedUri != null) {
                updateAppCustomization(pkg) { it.copy(customIconUri = savedUri) }
                showToast("Custom app icon applied")
            } else {
                showToast("Failed to import icon image")
            }
        }
    }

    fun onLocalFontPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val path = iconPackManager.copyLocalFontToInternal(uri)
            if (path != null) {
                updateDraftSettings { it.copy(fontId = "local_custom", customFontPath = path) }
                showToast("Imported local font — tap Apply to save")
            } else {
                showToast("Could not import font file")
            }
        }
    }

    fun resetLocalUsageStats() {
        viewModelScope.launch {
            dao.resetAllUsageStats()
            showToast("Local app usage statistics cleared")
        }
    }

    // Page & Wallpaper Management
    fun addHomePage() {
        viewModelScope.launch {
            val current = dao.getPagesOnce()
            val nextIdx = current.size
            val wallpapers = listOf(
                WallpaperSourceType.CURATED_AURORA.name,
                WallpaperSourceType.CURATED_DUNES.name,
                WallpaperSourceType.CURATED_OBSIDIAN.name
            )
            dao.insertPage(
                HomePageEntity(
                    pageIndex = nextIdx,
                    isDefault = false,
                    wallpaperType = wallpapers[nextIdx % wallpapers.size]
                )
            )
            showToast("Added home page ${nextIdx + 1}")
        }
    }

    fun deleteHomePage(page: HomePageEntity) {
        viewModelScope.launch {
            val all = dao.getPagesOnce()
            if (all.size <= 1) {
                showToast("At least one home page is required")
                return@launch
            }
            dao.deleteItemsOnPage(page.id)
            dao.deletePage(page.id)
            val remaining = dao.getPagesOnce().sortedBy { it.pageIndex }
            val needDefault = remaining.none { it.isDefault }
            remaining.forEachIndexed { idx, p ->
                dao.updatePage(p.copy(pageIndex = idx, isDefault = if (needDefault) idx == 0 else p.isDefault))
            }
            if (_currentPageIndex.value >= remaining.size) {
                _currentPageIndex.value = (remaining.size - 1).coerceAtLeast(0)
            }
        }
    }

    fun setDefaultHomePage(pageId: Long) {
        viewModelScope.launch {
            dao.getPagesOnce().forEach { p ->
                dao.updatePage(p.copy(isDefault = p.id == pageId))
            }
            showToast("Default home page updated")
        }
    }

    fun moveHomePage(pageId: Long, delta: Int) {
        viewModelScope.launch {
            val sorted = dao.getPagesOnce().sortedBy { it.pageIndex }.toMutableList()
            val idx = sorted.indexOfFirst { it.id == pageId }
            val targetIdx = idx + delta
            if (idx < 0 || targetIdx !in sorted.indices) return@launch
            val moving = sorted.removeAt(idx)
            sorted.add(targetIdx, moving)
            sorted.forEachIndexed { i, p -> dao.updatePage(p.copy(pageIndex = i)) }
        }
    }

    fun applyWallpaperToPage(
        pageId: Long?, // null => apply to ALL pages
        type: WallpaperSourceType,
        ref: String,
        alsoSetSystemWallpaper: Boolean = false
    ) {
        viewModelScope.launch {
            val targets = if (pageId == null) dao.getPagesOnce() else dao.getPagesOnce().filter { it.id == pageId }
            targets.forEach { p ->
                dao.updatePage(p.copy(wallpaperType = type.name, wallpaperRef = ref))
            }
            if (alsoSetSystemWallpaper) {
                val ok = when (type) {
                    WallpaperSourceType.CURATED_AURORA ->
                        hardware.applySystemWallpaperFromDrawable(R.drawable.img_wallpaper_aurora_1796234659680)
                    WallpaperSourceType.CURATED_DUNES ->
                        hardware.applySystemWallpaperFromDrawable(R.drawable.img_wallpaper_dunes_1796234660983)
                    WallpaperSourceType.CURATED_OBSIDIAN ->
                        hardware.applySystemWallpaperFromDrawable(R.drawable.img_wallpaper_obsidian_1796234661382)
                    WallpaperSourceType.LOCAL_IMAGE_URI ->
                        hardware.applySystemWallpaperFromUri(ref)
                    else -> false
                }
                showToast(if (ok) "Wallpaper applied to SlatePad & Android Home" else "Wallpaper applied to SlatePad")
            } else {
                showToast("Wallpaper updated")
            }
        }
    }

    fun importLocalWallpaperImage(uri: Uri, targetPageId: Long?, alsoSystem: Boolean) {
        viewModelScope.launch {
            val copied = iconPackManager.copyLocalImageToInternal(uri, "wallpaper")
            if (copied != null) {
                applyWallpaperToPage(targetPageId, WallpaperSourceType.LOCAL_IMAGE_URI, copied, alsoSystem)
            } else {
                showToast("Could not import wallpaper image")
            }
        }
    }

    fun addImagesToDailyWallpaperAlbum(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val copied = uris.mapNotNull { iconPackManager.copyLocalImageToInternal(it, "daily_wp") }
            if (copied.isNotEmpty()) {
                updateSettingsDirectly { s ->
                    s.copy(
                        dailyWallpaperAlbumUris = (s.dailyWallpaperAlbumUris + copied).distinct(),
                        dailyWallpaperEnabled = true
                    )
                }
                showToast("Added ${copied.size} local photo(s) to daily wallpaper album")
            }
        }
    }

    fun advanceDailyWallpaperNow() {
        viewModelScope.launch {
            val s = savedSettings.value
            if (s.dailyWallpaperAlbumUris.isEmpty()) {
                showToast("Add local album photos first")
                return@launch
            }
            val nextIdx = (s.dailyWallpaperCurrentIndex + 1) % s.dailyWallpaperAlbumUris.size
            val uri = s.dailyWallpaperAlbumUris[nextIdx]
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            settingsRepo.saveSettings(
                s.copy(
                    dailyWallpaperCurrentIndex = nextIdx,
                    dailyWallpaperLastChangedDay = dayOfYear
                )
            )
            applyWallpaperToPage(null, WallpaperSourceType.LOCAL_IMAGE_URI, uri, false)
        }
    }

    // Profiles & Local Schedules
    fun saveCurrentConfigAsProfile(name: String, presetType: String = "CUSTOM") {
        viewModelScope.launch {
            val current = effectiveSettings.value
            val hiddenCsv = customizations.value.filter { it.isHidden }.joinToString(",") { it.packageName }
            val dockCsv = homeItems.value.filter { it.isDockItem }.sortedBy { it.dockOrder }
                .joinToString(",") { it.packageName }
            dao.insertProfile(
                ProfileEntity(
                    name = name.ifBlank { "Custom Profile" },
                    presetType = presetType,
                    settingsJson = settingsRepo.toJson(current),
                    hiddenPackagesCsv = hiddenCsv,
                    dockPackagesCsv = dockCsv,
                    isActive = false
                )
            )
            showToast("Saved local profile '$name'")
        }
    }

    fun activateProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            val parsed = settingsRepo.fromJson(profile.settingsJson)
            if (parsed != null) {
                settingsRepo.saveSettings(parsed)
                if (_draftSettings.value != null) _draftSettings.value = parsed
            }
            dao.deactivateAllProfiles()
            dao.updateProfile(profile.copy(isActive = true))

            // Apply profile's hidden visibility if specified
            if (profile.hiddenPackagesCsv.isNotBlank()) {
                val hiddenSet = profile.hiddenPackagesCsv.split(",").filter { it.isNotBlank() }.toSet()
                val currentCustoms = dao.getAppCustomizationsOnce()
                currentCustoms.forEach { c ->
                    if (c.isHidden != hiddenSet.contains(c.packageName)) {
                        dao.upsertAppCustomization(c.copy(isHidden = hiddenSet.contains(c.packageName)))
                    }
                }
                hiddenSet.forEach { pkg ->
                    if (currentCustoms.none { it.packageName == pkg }) {
                        dao.upsertAppCustomization(AppCustomizationEntity(pkg, isHidden = true))
                    }
                }
            }
            showToast("Switched to '${profile.name}' profile")
        }
    }

    fun updateProfileSchedule(profile: ProfileEntity, enabled: Boolean, startHour: Int, endHour: Int) {
        viewModelScope.launch {
            dao.updateProfile(
                profile.copy(
                    scheduleEnabled = enabled,
                    scheduleStartHour = startHour.coerceIn(0, 23),
                    scheduleEndHour = endHour.coerceIn(0, 23)
                )
            )
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            dao.deleteProfile(profile.id)
            showToast("Deleted profile '${profile.name}'")
        }
    }

    private suspend fun checkScheduledProfileAndDailyWallpaper() {
        // Daily wallpaper rotation check
        val s = settingsRepo.getSettingsOnce()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (s.dailyWallpaperEnabled && s.dailyWallpaperAlbumUris.isNotEmpty() && s.dailyWallpaperLastChangedDay != today) {
            val nextIdx = (s.dailyWallpaperCurrentIndex + 1) % s.dailyWallpaperAlbumUris.size
            val uri = s.dailyWallpaperAlbumUris[nextIdx]
            settingsRepo.saveSettings(s.copy(dailyWallpaperCurrentIndex = nextIdx, dailyWallpaperLastChangedDay = today))
            dao.getPagesOnce().forEach { p ->
                dao.updatePage(p.copy(wallpaperType = WallpaperSourceType.LOCAL_IMAGE_URI.name, wallpaperRef = uri))
            }
        }

        // Local scheduled profile activation check
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val scheduled = dao.getProfilesOnce().firstOrNull { p ->
            if (!p.scheduleEnabled) return@firstOrNull false
            if (p.scheduleStartHour < p.scheduleEndHour) {
                hour in p.scheduleStartHour until p.scheduleEndHour
            } else {
                hour >= p.scheduleStartHour || hour < p.scheduleEndHour
            }
        }
        if (scheduled != null && !scheduled.isActive) {
            activateProfile(scheduled)
        }
    }

    // Weather (Local Open-Meteo, optional coarse location)
    fun refreshWeather() {
        viewModelScope.launch {
            val s = effectiveSettings.value
            _weather.value = _weather.value.copy(cityName = s.weatherCityName, isLoading = true)
            _weather.value = weatherRepo.fetchWeather(s.weatherCityName, s.weatherLatitude, s.weatherLongitude)
        }
    }

    fun searchWeatherCities(query: String) {
        viewModelScope.launch {
            _cityResults.value = weatherRepo.searchCities(query)
        }
    }

    fun selectWeatherCity(city: CitySearchResult) {
        val label = if (city.country.isNotBlank()) "${city.name}, ${city.country}" else city.name
        updateSettingsDirectly {
            it.copy(
                weatherCityName = label,
                weatherLatitude = city.latitude,
                weatherLongitude = city.longitude
            )
        }
        _cityResults.value = emptyList()
        viewModelScope.launch {
            _weather.value = weatherRepo.fetchWeather(label, city.latitude, city.longitude)
        }
    }

    fun refreshWeatherFromDeviceLocation() {
        viewModelScope.launch {
            val loc = weatherRepo.getLastKnownCoarseLocation()
            if (loc != null) {
                updateSettingsDirectly {
                    it.copy(
                        weatherCityName = "Local Area",
                        weatherLatitude = loc.first,
                        weatherLongitude = loc.second
                    )
                }
                _weather.value = weatherRepo.fetchWeather("Local Area", loc.first, loc.second)
                showToast("Updated weather & sunrise/sunset from device location")
            } else {
                showToast("Coarse location unavailable; pick a city manually instead")
            }
        }
    }

    // Hardware Quick Actions
    fun toggleFlashlight() {
        val (on, msg) = hardware.toggleFlashlight()
        _torchEnabled.value = on
        showToast(msg)
    }

    // Local Backup & Selective Restore via SAF
    fun exportBackupToUri(uri: Uri, selection: BackupSelection) {
        viewModelScope.launch {
            val res = backupManager.exportToUri(uri, selection)
            showToast(res.getOrElse { "Export failed: ${it.localizedMessage}" })
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.inspectBackupUri(uri)
            res.onSuccess {
                _inspectedBackup.value = it
                showToast("Backup loaded — select categories to restore")
            }.onFailure {
                showToast("Could not read backup: ${it.localizedMessage}")
            }
        }
    }

    fun confirmSelectiveRestore(selection: BackupSelection) {
        val payload = _inspectedBackup.value ?: return
        viewModelScope.launch {
            val res = backupManager.restoreFromPayload(payload, selection)
            _inspectedBackup.value = null
            showToast(res.getOrElse { "Restore failed: ${it.localizedMessage}" })
            reloadInstalledApps()
        }
    }

    fun dismissInspectedBackup() {
        _inspectedBackup.value = null
    }

    override fun onCleared() {
        super.onCleared()
        widgetHost.stopListening()
    }
}
