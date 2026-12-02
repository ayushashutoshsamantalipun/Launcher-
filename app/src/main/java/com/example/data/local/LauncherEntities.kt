package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "home_pages")
data class HomePageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageIndex: Int,
    val isDefault: Boolean = false,
    val wallpaperType: String = "CURATED_AURORA",
    val wallpaperRef: String = ""
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageId: Long,
    val itemType: String, // APP, FOLDER, WIDGET, STICKER, WEATHER_WIDGET
    val packageName: String = "",
    val activityName: String = "",
    val folderId: Long = 0,
    val appWidgetId: Int = -1,
    val stickerEmoji: String = "",
    val stickerAnimated: Boolean = false,
    val label: String = "",
    val gridCol: Int = 0,
    val gridRow: Int = 0,
    val freeXFraction: Float = 0.1f,
    val freeYFraction: Float = 0.1f,
    val spanCols: Int = 1,
    val spanRows: Int = 1,
    val iconScale: Float = 1.0f,
    val isDockItem: Boolean = false,
    val dockOrder: Int = 0
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "Folder",
    val gridColumns: Int = 3,
    val backgroundColorArgb: Long = 0xFF131C31,
    val backgroundAlpha: Float = 0.86f,
    val quickOpenLayout: Boolean = false,
    val memberPackagesCsv: String = "" // Ordered packageName list separated by comma
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val iconScale: Float = 1.0f,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val isPinned: Boolean = false,
    val emojiTag: String = "",
    val labelTag: String = "",
    val showBatteryBadge: Boolean = false,
    val launchCount: Int = 0,
    val lastOpenedMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetType: String, // WORK, MINIMAL, GAMING, PRIVACY, CUSTOM
    val settingsJson: String,
    val hiddenPackagesCsv: String = "",
    val dockPackagesCsv: String = "",
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 9,
    val scheduleEndHour: Int = 18,
    val isActive: Boolean = false
)
