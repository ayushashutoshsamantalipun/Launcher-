package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    // Pages
    @Query("SELECT * FROM home_pages ORDER BY pageIndex ASC")
    fun observePages(): Flow<List<HomePageEntity>>

    @Query("SELECT * FROM home_pages ORDER BY pageIndex ASC")
    suspend fun getPagesOnce(): List<HomePageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: HomePageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<HomePageEntity>)

    @Update
    suspend fun updatePage(page: HomePageEntity)

    @Query("DELETE FROM home_pages WHERE id = :pageId")
    suspend fun deletePage(pageId: Long)

    @Query("DELETE FROM home_pages")
    suspend fun clearPages()

    // Home & Dock Items
    @Query("SELECT * FROM home_items ORDER BY dockOrder ASC, id ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items ORDER BY dockOrder ASC, id ASC")
    suspend fun getHomeItemsOnce(): List<HomeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItems(items: List<HomeItemEntity>)

    @Update
    suspend fun updateHomeItem(item: HomeItemEntity)

    @Query("DELETE FROM home_items WHERE id = :itemId")
    suspend fun deleteHomeItem(itemId: Long)

    @Query("DELETE FROM home_items WHERE pageId = :pageId AND isDockItem = 0")
    suspend fun deleteItemsOnPage(pageId: Long)

    @Query("DELETE FROM home_items WHERE isDockItem = 1")
    suspend fun clearDockItems()

    @Query("DELETE FROM home_items")
    suspend fun clearHomeItems()

    // Folders
    @Query("SELECT * FROM folders ORDER BY id ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY id ASC")
    suspend fun getFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM folders")
    suspend fun clearFolders()

    // App Customizations & Local Usage Statistics
    @Query("SELECT * FROM app_customizations")
    fun observeAppCustomizations(): Flow<List<AppCustomizationEntity>>

    @Query("SELECT * FROM app_customizations")
    suspend fun getAppCustomizationsOnce(): List<AppCustomizationEntity>

    @Query("SELECT * FROM app_customizations WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppCustomization(packageName: String): AppCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppCustomization(entity: AppCustomizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppCustomizations(entities: List<AppCustomizationEntity>)

    @Query("UPDATE app_customizations SET launchCount = 0, lastOpenedMillis = 0")
    suspend fun resetAllUsageStats()

    @Query("DELETE FROM app_customizations")
    suspend fun clearAppCustomizations()

    // Profiles
    @Query("SELECT * FROM profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY id ASC")
    suspend fun getProfilesOnce(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<ProfileEntity>)

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Query("UPDATE profiles SET isActive = 0")
    suspend fun deactivateAllProfiles()

    @Query("DELETE FROM profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("DELETE FROM profiles")
    suspend fun clearProfiles()
}
