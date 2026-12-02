package com.example.data.model

import android.graphics.drawable.Drawable
import com.squareup.moshi.JsonClass

data class AppShortcutInfo(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String
)

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val displayLabel: String,
    val firstInstallTime: Long,
    val icon: Drawable?,
    val customIconUri: String? = null,
    val iconScale: Float = 1.0f,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val isPinned: Boolean = false,
    val emojiTag: String = "",
    val labelTag: String = "",
    val showBatteryBadge: Boolean = false,
    val launchCount: Int = 0,
    val lastOpenedMillis: Long = 0L,
    val shortcuts: List<AppShortcutInfo> = emptyList()
)

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

enum class HomeItemType {
    APP, FOLDER, WIDGET, STICKER, WEATHER_WIDGET
}

enum class IconShapeType(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded Square"),
    TEARDROP("Teardrop"),
    SQUARE("Square"),
    HEXAGON("Hexagon")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED"),
    CUSTOM("Custom"),
    SYSTEM("Follow System"),
    AUTO_SCHEDULE("Scheduled"),
    AUTO_SUNRISE_SUNSET("Sunrise / Sunset")
}

enum class DrawerLayoutMode(val label: String) {
    GRID("Grid"),
    LIST("List")
}

enum class DrawerSortMode(val label: String) {
    SMART("Smart"),
    ALPHABETICAL("A–Z"),
    MOST_USED("Most Used"),
    RECENTLY_OPENED("Recent"),
    RECENTLY_INSTALLED("Newest")
}

enum class DrawerBackgroundMode(val label: String) {
    WALLPAPER_BLUR("Wallpaper Blur"),
    SOLID("Solid Colour"),
    GRADIENT("Gradient"),
    TRANSPARENT("Transparent")
}

enum class PageTransitionType(val label: String) {
    SLIDE("Slide"),
    DEPTH("Depth"),
    SCALE("Scale"),
    FADE("Fade"),
    CUBE("Cube"),
    NONE("None")
}

enum class AppOpenAnimationType(val label: String) {
    SCALE_UP("Zoom Reveal"),
    SLIDE_UP("Slide Up"),
    FADE("Crossfade"),
    SYSTEM("System Default")
}

enum class AnimationSpeed(val label: String, val multiplier: Float) {
    SLOW("Relaxed", 1.35f),
    MEDIUM("Balanced", 1.0f),
    FAST("Snappy (144Hz)", 0.65f),
    INSTANT("Instant", 0.05f)
}

enum class BatteryBadgeStyle(val label: String) {
    PILL("Pill"),
    RING("Ring"),
    MINIMAL("Text")
}

enum class WallpaperSourceType {
    CURATED_AURORA,
    CURATED_DUNES,
    CURATED_OBSIDIAN,
    SYSTEM_LIVE,
    LOCAL_IMAGE_URI,
    ANIMATED_AMBIENT,
    SOLID_COLOR
}

enum class GestureTrigger(val label: String, val description: String) {
    SWIPE_UP("Swipe Up", "Drag upward anywhere on empty home space"),
    SWIPE_DOWN("Swipe Down", "Drag downward on home space"),
    DOUBLE_TAP("Double Tap", "Quickly tap empty home space twice"),
    PINCH("Pinch In", "Pinch two fingers together on home screen"),
    TWO_FINGER_SWIPE("Two-Finger Swipe", "Swipe vertically using two fingers"),
    TAP_EMPTY("Tap Empty Space", "Single tap on empty home space"),
    LONG_PRESS_EMPTY("Long-Press Empty Space", "Press and hold empty home space")
}

enum class GestureAction(val label: String) {
    NONE("Do Nothing"),
    OPEN_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open App Search"),
    OPEN_QUICK_PANEL("Open Quick Action Panel"),
    OPEN_SETTINGS("Open Launcher Settings"),
    OPEN_HIDDEN_VAULT("Open Hidden Vault"),
    TOGGLE_THEME("Toggle Light / Dark Theme"),
    OPEN_ASSISTANT("Open Device Assistant"),
    OPEN_QUICK_SETTINGS("Expand System Quick Settings"),
    LOCK_SCREEN("Lock Screen / Sleep Info"),
    LAUNCH_APP("Launch Assigned App"),
    OPEN_PAGE_MANAGER("Manage Home Pages")
}

@JsonClass(generateAdapter = true)
data class LauncherSettings(
    // Home Screen
    val freePlacementEnabled: Boolean = true,
    val preciseOverlapMode: Boolean = false,
    val hideAppLabels: Boolean = false,
    val globalIconScale: Float = 1.0f,
    val gridColumnsLandscape: Int = 8,
    val gridRowsLandscape: Int = 5,
    val gridColumnsPortrait: Int = 5,
    val gridRowsPortrait: Int = 7,
    val showFloatingSettingsShortcut: Boolean = false,

    // Dock
    val dockMaxApps: Int = 6,
    val dockAutoHide: Boolean = false,
    val dockIconSizeDp: Int = 54,
    val dockBackgroundArgb: Long = 0xFF0F172A,
    val dockBackgroundAlpha: Float = 0.72f,

    // App Drawer
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.GRID,
    val drawerSortMode: DrawerSortMode = DrawerSortMode.SMART,
    val drawerBackgroundMode: DrawerBackgroundMode = DrawerBackgroundMode.WALLPAPER_BLUR,
    val drawerSolidColorArgb: Long = 0xFF0B1120,
    val drawerGradientEndArgb: Long = 0xFF1E293B,
    val drawerBlurPercent: Int = 25, // Default 20-30% per spec
    val drawerMonochromeIcons: Boolean = false,
    val drawerIconTintEnabled: Boolean = false,
    val drawerIconTintArgb: Long = 0xFF22D3EE,

    // Customization & Themes
    val selectedIconPackPackage: String = "",
    val iconShape: IconShapeType = IconShapeType.SQUIRCLE,
    val homeIconTintEnabled: Boolean = false,
    val homeIconTintArgb: Long = 0xFFFFFFFF,
    val fontId: String = "plus_jakarta",
    val customFontPath: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useMaterialYou: Boolean = false,
    val customAccentArgb: Long = 0xFF22D3EE,
    val customSurfaceArgb: Long = 0xFF0B1120,
    val customThemeDarkBase: Boolean = true,
    val autoDarkStartHour: Int = 19,
    val autoDarkEndHour: Int = 7,

    // Animations & Performance
    val pageTransition: PageTransitionType = PageTransitionType.DEPTH,
    val appOpenAnimation: AppOpenAnimationType = AppOpenAnimationType.SCALE_UP,
    val animationSpeed: AnimationSpeed = AnimationSpeed.MEDIUM,
    val reduceMotion: Boolean = false,
    val batterySaverAutoReduceEffects: Boolean = true,

    // Gestures
    val gestureSwipeUp: GestureAction = GestureAction.OPEN_DRAWER,
    val gestureSwipeDown: GestureAction = GestureAction.OPEN_QUICK_PANEL,
    val gestureDoubleTap: GestureAction = GestureAction.OPEN_SEARCH,
    val gesturePinch: GestureAction = GestureAction.OPEN_PAGE_MANAGER,
    val gestureTwoFingerSwipe: GestureAction = GestureAction.OPEN_HIDDEN_VAULT,
    val gestureTapEmpty: GestureAction = GestureAction.NONE,
    val gestureLongPressEmpty: GestureAction = GestureAction.OPEN_SETTINGS,
    val gestureLaunchAppPackage: String = "",

    // Privacy & Stats
    val requireAuthForHiddenVault: Boolean = true,
    val appLockRelockMinutes: Int = 2,
    val trackLocalUsageStats: Boolean = true,

    // Extra / Fun Features
    val liveBatteryIconEffect: Boolean = false, // Default Off per spec
    val liveWeatherIconEffect: Boolean = false, // Default Off per spec
    val animatedWallpapersEnabled: Boolean = false,
    val batteryBadgeStyle: BatteryBadgeStyle = BatteryBadgeStyle.PILL,
    val soundEffectsEnabled: Boolean = false,
    val soundEffectsVolume: Float = 0.5f,
    val soundGlobalMute: Boolean = false,

    // Daily Local Album Wallpaper
    val dailyWallpaperEnabled: Boolean = false,
    val dailyWallpaperAlbumUris: List<String> = emptyList(),
    val dailyWallpaperCurrentIndex: Int = 0,
    val dailyWallpaperLastChangedDay: Int = 0,

    // Weather Widget (Local Open-Meteo, no account)
    val weatherCityName: String = "Bengaluru",
    val weatherLatitude: Double = 12.9716,
    val weatherLongitude: Double = 77.5946,
    val weatherUseCelsius: Boolean = true
) {
    fun actionFor(trigger: GestureTrigger): GestureAction = when (trigger) {
        GestureTrigger.SWIPE_UP -> gestureSwipeUp
        GestureTrigger.SWIPE_DOWN -> gestureSwipeDown
        GestureTrigger.DOUBLE_TAP -> gestureDoubleTap
        GestureTrigger.PINCH -> gesturePinch
        GestureTrigger.TWO_FINGER_SWIPE -> gestureTwoFingerSwipe
        GestureTrigger.TAP_EMPTY -> gestureTapEmpty
        GestureTrigger.LONG_PRESS_EMPTY -> gestureLongPressEmpty
    }

    fun withGesture(trigger: GestureTrigger, action: GestureAction): LauncherSettings = when (trigger) {
        GestureTrigger.SWIPE_UP -> copy(gestureSwipeUp = action)
        GestureTrigger.SWIPE_DOWN -> copy(gestureSwipeDown = action)
        GestureTrigger.DOUBLE_TAP -> copy(gestureDoubleTap = action)
        GestureTrigger.PINCH -> copy(gesturePinch = action)
        GestureTrigger.TWO_FINGER_SWIPE -> copy(gestureTwoFingerSwipe = action)
        GestureTrigger.TAP_EMPTY -> copy(gestureTapEmpty = action)
        GestureTrigger.LONG_PRESS_EMPTY -> copy(gestureLongPressEmpty = action)
    }
}

data class WeatherState(
    val cityName: String = "Bengaluru",
    val temperatureC: Double? = null,
    val weatherCode: Int = 0,
    val conditionLabel: String = "Tap to refresh",
    val windKmh: Double? = null,
    val sunriseHour: Float = 6.5f,
    val sunsetHour: Float = 18.75f,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedMillis: Long = 0L
)

data class CitySearchResult(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

data class BatteryTelemetry(
    val percent: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false
)

data class BackupSelection(
    val includeHomeLayout: Boolean = true,
    val includeAppIcons: Boolean = true,
    val includeWallpapers: Boolean = true,
    val includeFolders: Boolean = true,
    val includeGestures: Boolean = true,
    val includeThemes: Boolean = true,
    val includeProfiles: Boolean = true,
    val includeLauncherSettings: Boolean = true
)
