package com.example.system

import android.app.Activity
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import com.example.data.local.AppCustomizationEntity
import com.example.data.model.AppOpenAnimationType
import com.example.data.model.AppShortcutInfo
import com.example.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class AppDiscoveryManager(
    private val context: Context,
    private val iconPackManager: IconPackManager
) {
    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    private val iconCache = LruCache<String, Drawable>(160)

    fun clearIconCache() {
        iconCache.evictAll()
    }

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                clearIconCache()
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    suspend fun loadInstalledApps(
        customizations: Map<String, AppCustomizationEntity>,
        activeIconPackPackage: String
    ): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val myPkg = context.packageName
        val seen = HashSet<String>()
        val result = ArrayList<InstalledApp>(resolveInfos.size)

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            val act = info.activityInfo?.name ?: continue
            if (pkg == myPkg || !seen.add(pkg)) continue

            val originalLabel = runCatching { info.loadLabel(packageManager).toString() }
                .getOrDefault(pkg)
            val custom = customizations[pkg]
            val cacheKey = "$activeIconPackPackage|$pkg/$act"
            val icon = iconCache.get(cacheKey) ?: run {
                val packed = if (activeIconPackPackage.isNotBlank()) {
                    iconPackManager.loadIconFromPack(activeIconPackPackage, pkg, act)
                } else null
                val resolved = packed ?: runCatching { info.loadIcon(packageManager) }.getOrNull()
                if (resolved != null) iconCache.put(cacheKey, resolved)
                resolved
            }

            val installTime = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).firstInstallTime
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }
            }.getOrDefault(0L)

            val shortcuts = queryShortcutsSafe(pkg)

            result.add(
                InstalledApp(
                    packageName = pkg,
                    activityName = act,
                    originalLabel = originalLabel,
                    displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: originalLabel,
                    firstInstallTime = installTime,
                    icon = icon,
                    customIconUri = custom?.customIconUri,
                    iconScale = custom?.iconScale ?: 1.0f,
                    isHidden = custom?.isHidden ?: false,
                    isLocked = custom?.isLocked ?: false,
                    isPinned = custom?.isPinned ?: false,
                    emojiTag = custom?.emojiTag ?: "",
                    labelTag = custom?.labelTag ?: "",
                    showBatteryBadge = custom?.showBatteryBadge ?: false,
                    launchCount = custom?.launchCount ?: 0,
                    lastOpenedMillis = custom?.lastOpenedMillis ?: 0L,
                    shortcuts = shortcuts
                )
            )
        }
        result.sortedBy { it.displayLabel.lowercase() }
    }

    private fun queryShortcutsSafe(packageName: String): List<AppShortcutInfo> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        val la = launcherApps ?: return emptyList()
        if (!la.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            la.getShortcuts(query, Process.myUserHandle())?.take(4)?.map { s ->
                AppShortcutInfo(
                    id = s.id,
                    packageName = s.`package`,
                    shortLabel = s.shortLabel?.toString().orEmpty(),
                    longLabel = s.longLabel?.toString().orEmpty()
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun launchApp(
        activity: Activity?,
        packageName: String,
        activityName: String,
        animationType: AppOpenAnimationType,
        reduceMotion: Boolean
    ): Boolean {
        val launchIntent = if (activityName.isNotBlank()) {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(packageName, activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } else {
            packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } ?: return false

        return runCatching {
            val bundle = if (!reduceMotion && activity != null) {
                when (animationType) {
                    AppOpenAnimationType.FADE -> ActivityOptions.makeCustomAnimation(
                        activity,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                    ).toBundle()
                    AppOpenAnimationType.SLIDE_UP -> ActivityOptions.makeCustomAnimation(
                        activity,
                        android.R.anim.slide_in_left,
                        android.R.anim.fade_out
                    ).toBundle()
                    AppOpenAnimationType.SCALE_UP -> {
                        val decor = activity.window?.decorView
                        if (decor != null) {
                            ActivityOptions.makeScaleUpAnimation(
                                decor,
                                decor.width / 2,
                                decor.height / 2,
                                decor.width / 6,
                                decor.height / 6
                            ).toBundle()
                        } else null
                    }
                    AppOpenAnimationType.SYSTEM -> null
                }
            } else null

            if (bundle != null && activity != null) {
                activity.startActivity(launchIntent, bundle)
            } else {
                context.startActivity(launchIntent)
            }
            true
        }.getOrDefault(false)
    }

    fun launchShortcut(packageName: String, shortcutId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val la = launcherApps ?: return false
        return runCatching {
            la.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isDefaultHomeLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun buildDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
