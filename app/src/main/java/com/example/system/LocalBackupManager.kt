package com.example.system

import android.content.Context
import android.net.Uri
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.HomePageEntity
import com.example.data.local.LauncherDao
import com.example.data.local.ProfileEntity
import com.example.data.local.SettingsRepository
import com.example.data.model.BackupSelection
import com.example.data.model.LauncherSettings
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class LocalBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val appName: String = "SlatePad",
    val settings: LauncherSettings? = null,
    val pages: List<HomePageEntity>? = null,
    val homeItems: List<HomeItemEntity>? = null,
    val folders: List<FolderEntity>? = null,
    val appCustomizations: List<AppCustomizationEntity>? = null,
    val profiles: List<ProfileEntity>? = null
)

class LocalBackupManager(
    private val context: Context,
    private val dao: LauncherDao,
    private val settingsRepo: SettingsRepository
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(LocalBackupPayload::class.java).indent("  ")

    suspend fun exportToUri(uri: Uri, selection: BackupSelection): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = settingsRepo.getSettingsOnce()
            val payload = LocalBackupPayload(
                settings = if (selection.includeLauncherSettings || selection.includeGestures || selection.includeThemes) {
                    currentSettings
                } else null,
                pages = if (selection.includeHomeLayout || selection.includeWallpapers) dao.getPagesOnce() else null,
                homeItems = if (selection.includeHomeLayout) dao.getHomeItemsOnce() else null,
                folders = if (selection.includeFolders) dao.getFoldersOnce() else null,
                appCustomizations = if (selection.includeAppIcons) dao.getAppCustomizationsOnce() else null,
                profiles = if (selection.includeProfiles) dao.getProfilesOnce() else null
            )
            val json = adapter.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(json.toByteArray(Charsets.UTF_8))
                os.flush()
            } ?: error("Unable to open destination file")
            "Local backup exported successfully"
        }
    }

    suspend fun inspectBackupUri(uri: Uri): Result<LocalBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().readText()
            } ?: error("Unable to read backup file")
            adapter.fromJson(json) ?: error("Invalid SlatePad backup file")
        }
    }

    suspend fun restoreFromPayload(payload: LocalBackupPayload, selection: BackupSelection): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existingSettings = settingsRepo.getSettingsOnce()
                var mergedSettings = existingSettings

                payload.settings?.let { incoming ->
                    if (selection.includeLauncherSettings) {
                        mergedSettings = incoming
                    }
                    if (selection.includeGestures && !selection.includeLauncherSettings) {
                        mergedSettings = mergedSettings.copy(
                            gestureSwipeUp = incoming.gestureSwipeUp,
                            gestureSwipeDown = incoming.gestureSwipeDown,
                            gestureDoubleTap = incoming.gestureDoubleTap,
                            gesturePinch = incoming.gesturePinch,
                            gestureTwoFingerSwipe = incoming.gestureTwoFingerSwipe,
                            gestureTapEmpty = incoming.gestureTapEmpty,
                            gestureLongPressEmpty = incoming.gestureLongPressEmpty,
                            gestureLaunchAppPackage = incoming.gestureLaunchAppPackage
                        )
                    }
                    if (selection.includeThemes && !selection.includeLauncherSettings) {
                        mergedSettings = mergedSettings.copy(
                            themeMode = incoming.themeMode,
                            useMaterialYou = incoming.useMaterialYou,
                            customAccentArgb = incoming.customAccentArgb,
                            customSurfaceArgb = incoming.customSurfaceArgb,
                            customThemeDarkBase = incoming.customThemeDarkBase,
                            autoDarkStartHour = incoming.autoDarkStartHour,
                            autoDarkEndHour = incoming.autoDarkEndHour,
                            fontId = incoming.fontId,
                            iconShape = incoming.iconShape,
                            selectedIconPackPackage = incoming.selectedIconPackPackage
                        )
                    }
                    if (selection.includeWallpapers && !selection.includeLauncherSettings) {
                        mergedSettings = mergedSettings.copy(
                            dailyWallpaperEnabled = incoming.dailyWallpaperEnabled,
                            dailyWallpaperAlbumUris = incoming.dailyWallpaperAlbumUris,
                            animatedWallpapersEnabled = incoming.animatedWallpapersEnabled
                        )
                    }
                    settingsRepo.saveSettings(mergedSettings)
                }

                if (selection.includeHomeLayout && payload.pages != null) {
                    dao.clearPages()
                    dao.insertPages(payload.pages)
                } else if (selection.includeWallpapers && payload.pages != null) {
                    val currentPages = dao.getPagesOnce()
                    payload.pages.forEachIndexed { idx, incomingPage ->
                        val target = currentPages.getOrNull(idx)
                        if (target != null) {
                            dao.updatePage(
                                target.copy(
                                    wallpaperType = incomingPage.wallpaperType,
                                    wallpaperRef = incomingPage.wallpaperRef
                                )
                            )
                        }
                    }
                }

                if (selection.includeHomeLayout && payload.homeItems != null) {
                    dao.clearHomeItems()
                    // Re-seed items except orphaned system widget IDs from another device
                    dao.insertHomeItems(payload.homeItems.filter { it.itemType != "WIDGET" })
                }

                if (selection.includeFolders && payload.folders != null) {
                    dao.clearFolders()
                    dao.insertFolders(payload.folders)
                }

                if (selection.includeAppIcons && payload.appCustomizations != null) {
                    dao.clearAppCustomizations()
                    dao.upsertAppCustomizations(payload.appCustomizations)
                }

                if (selection.includeProfiles && payload.profiles != null) {
                    dao.clearProfiles()
                    dao.insertProfiles(payload.profiles)
                }

                "Selected categories restored locally"
            }
        }
}
