package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity
import com.example.data.model.BackupSelection
import com.example.data.model.BatteryBadgeStyle
import com.example.data.model.BatteryTelemetry
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.system.LocalBackupPayload

@Composable
fun PrivacySettingsSection(
    settings: LauncherSettings,
    installedApps: List<InstalledApp>,
    isDeviceSecured: Boolean,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenHiddenVault: () -> Unit,
    onToggleAppLock: (InstalledApp) -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onResetUsageStats: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Android Security & Biometric APIs")
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDeviceSecured) "Device Lock Active (BiometricPrompt / Keyguard)"
                        else "No Android Screen Lock Configured",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "SlatePad never stores plaintext passwords. Hidden Vault and App Lock delegate verification exclusively to Android's native BiometricPrompt and Keyguard hardware credentials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isDeviceSecured) {
                    OutlinedButton(onClick = onOpenSecuritySettings) {
                        Text("Configure Android Screen Lock")
                    }
                }
            }
        }

        SettingToggleRow(
            title = "Require Authentication for Hidden Vault",
            description = "Prompt for fingerprint, face, PIN, or pattern before opening the hidden apps page.",
            checked = settings.requireAuthForHiddenVault,
            onCheckedChange = { v -> onUpdate { it.copy(requireAuthForHiddenVault = v) } }
        )

        OutlinedButton(onClick = onOpenHiddenVault, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.VisibilityOff, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Hidden Vault (${installedApps.count { it.isHidden }} hidden)")
        }

        SettingSliderCard(
            title = "App Lock Auto-Relock Delay",
            description = "Re-require fingerprint or PIN after this many minutes since unlocking an app.",
            valueLabel = "${settings.appLockRelockMinutes} min",
            value = settings.appLockRelockMinutes.toFloat(),
            valueRange = 1f..30f,
            onValueChange = { v -> onUpdate { it.copy(appLockRelockMinutes = v.toInt()) } }
        )

        SettingSectionHeader("Locked Applications (${installedApps.count { it.isLocked }})")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            installedApps.take(20).forEach { app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .clickable { onToggleAppLock(app) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (app.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(app.displayLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = app.isLocked, onCheckedChange = { onToggleAppLock(app) })
                }
            }
        }

        SettingSectionHeader("Local App Usage Statistics")
        SettingToggleRow(
            title = "Track Local Launch Statistics",
            description = "Count app opens strictly on-device to power Smart Sorting in App Drawer.",
            checked = settings.trackLocalUsageStats,
            onCheckedChange = { v -> onUpdate { it.copy(trackLocalUsageStats = v) } }
        )
        OutlinedButton(onClick = onResetUsageStats, modifier = Modifier.fillMaxWidth()) {
            Text("Reset All Local Usage Statistics")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FunExtrasSettingsSection(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onConfigureWeatherLocation: () -> Unit,
    onAddDailyAlbumPhotos: () -> Unit,
    onAdvanceDailyNow: () -> Unit,
    onTestSound: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Live Icon Effects (Default Off)")
        SettingToggleRow(
            title = "Live Battery Icon Aura",
            description = "Subtle pulsing color halo reflecting charging / low-battery state. Auto-pauses in Battery Saver.",
            checked = settings.liveBatteryIconEffect,
            onCheckedChange = { v -> onUpdate { it.copy(liveBatteryIconEffect = v) } }
        )
        SettingToggleRow(
            title = "Live Weather Icon Tint",
            description = "Subtle ambient icon rim tint reflecting current local Open-Meteo weather condition.",
            checked = settings.liveWeatherIconEffect,
            onCheckedChange = { v -> onUpdate { it.copy(liveWeatherIconEffect = v) } }
        )
        Text("Battery % Badge Style (Enable per-app via Long-Press Menu)", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BatteryBadgeStyle.entries.forEach { st ->
                FilterChip(
                    selected = settings.batteryBadgeStyle == st,
                    onClick = { onUpdate { it.copy(batteryBadgeStyle = st) } },
                    label = { Text(st.label) }
                )
            }
        }

        SettingSectionHeader("Animated & Daily Local Wallpapers")
        SettingToggleRow(
            title = "Animated Ambient Wallpapers",
            description = "Enable subtle animated light motion on wallpapers. Automatically pauses during Battery Saver.",
            checked = settings.animatedWallpapersEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(animatedWallpapersEnabled = v) } }
        )
        SettingToggleRow(
            title = "Daily Random Local Album Wallpaper",
            description = "Rotate through locally chosen photos once per day without cloud services (${settings.dailyWallpaperAlbumUris.size} photos).",
            checked = settings.dailyWallpaperEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(dailyWallpaperEnabled = v) } }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddDailyAlbumPhotos, modifier = Modifier.weight(1f)) {
                Text("Select Local Photos")
            }
            OutlinedButton(
                onClick = onAdvanceDailyNow,
                enabled = settings.dailyWallpaperAlbumUris.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Switch Now")
            }
        }

        SettingSectionHeader("Weather Widget (Local Open-Meteo)")
        SettingToggleRow(
            title = "Use Celsius (°C)",
            description = "Display weather temperatures in Celsius (turn off for Fahrenheit).",
            checked = settings.weatherUseCelsius,
            onCheckedChange = { v -> onUpdate { it.copy(weatherUseCelsius = v) } }
        )
        OutlinedButton(onClick = onConfigureWeatherLocation, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Weather City: ${settings.weatherCityName}")
        }

        SettingSectionHeader("Sound Effects")
        SettingToggleRow(
            title = "Launcher Click & Swish Sounds",
            description = "Play subtle acoustic feedback on app launches and home gestures.",
            checked = settings.soundEffectsEnabled,
            onCheckedChange = { v -> onUpdate { it.copy(soundEffectsEnabled = v) } }
        )
        SettingToggleRow(
            title = "Global Sound Mute",
            description = "Instantly silence all launcher feedback sounds.",
            checked = settings.soundGlobalMute,
            onCheckedChange = { v -> onUpdate { it.copy(soundGlobalMute = v) } }
        )
        SettingSliderCard(
            title = "Sound Effects Volume",
            description = "Adjust playback volume for clicks and swishes.",
            valueLabel = "${(settings.soundEffectsVolume * 100).toInt()}%",
            value = settings.soundEffectsVolume,
            valueRange = 0.05f..1.0f,
            onValueChange = { v -> onUpdate { it.copy(soundEffectsVolume = v) } }
        )
        OutlinedButton(onClick = onTestSound) { Text("Preview Sound") }
    }
}

@Composable
fun ProfilesSettingsSection(
    profiles: List<ProfileEntity>,
    onActivateProfile: (ProfileEntity) -> Unit,
    onCreateProfile: (String) -> Unit,
    onUpdateSchedule: (ProfileEntity, Boolean, Int, Int) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Save Current Setup as Local Profile")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("New profile name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreateProfile(newName.trim())
                        newName = ""
                    }
                }
            ) {
                Icon(Icons.Filled.PersonAdd, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
            }
        }

        SettingSectionHeader("Available Local Profiles")
        profiles.forEach { profile ->
            Surface(
                color = if (profile.isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = profile.name + if (profile.isActive) " (Active)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Type: ${profile.presetType} • Stored 100% locally",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            Button(onClick = { onActivateProfile(profile) }) {
                                Text(if (profile.isActive) "Reapply" else "Activate")
                            }
                            if (profile.presetType == "CUSTOM") {
                                IconButton(onClick = { onDeleteProfile(profile) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete profile")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Local schedule (${profile.scheduleStartHour}:00 – ${profile.scheduleEndHour}:00)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Switch(
                            checked = profile.scheduleEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSchedule(profile, enabled, profile.scheduleStartHour, profile.scheduleEndHour)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdvancedSettingsSection(
    settings: LauncherSettings,
    isDefaultLauncher: Boolean,
    inspectedBackup: LocalBackupPayload?,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onExportBackup: (BackupSelection) -> Unit,
    onPickBackupFileToRestore: () -> Unit,
    onConfirmRestore: (BackupSelection) -> Unit,
    onDismissInspectedBackup: () -> Unit
) {
    var exportSelection by remember { mutableStateOf(BackupSelection()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("Default Home Launcher Integration")
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = if (isDefaultLauncher) "SlatePad is your Default Launcher"
                        else "Set SlatePad as Default Home App",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Required for system Home button integration and dynamic app shortcuts on HyperOS 2 / Android 14.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onRequestDefaultLauncher, modifier = Modifier.testTag("set_default_launcher_button")) {
                    Icon(Icons.Filled.Home, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isDefaultLauncher) "Manage" else "Set Default")
                }
            }
        }

        SettingSectionHeader("Performance & Xiaomi Pad 6 Optimization")
        SettingToggleRow(
            title = "Battery Saver Auto-Reduce Effects",
            description = "Automatically pause ambient animations, live icon halos, and blur when Android Battery Saver is active.",
            checked = settings.batterySaverAutoReduceEffects,
            onCheckedChange = { v -> onUpdate { it.copy(batterySaverAutoReduceEffects = v) } }
        )

        SettingSectionHeader("Local Backup & Selective Restore (Zero Cloud)")
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Choose categories to include when exporting a local JSON backup via Android Storage Access Framework:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BackupSelectionCheckboxes(
                    selection = exportSelection,
                    onChange = { exportSelection = it }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onExportBackup(exportSelection) },
                        modifier = Modifier.weight(1f).testTag("export_local_backup_button")
                    ) {
                        Icon(Icons.Filled.Backup, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Backup")
                    }
                    OutlinedButton(
                        onClick = onPickBackupFileToRestore,
                        modifier = Modifier.weight(1f).testTag("restore_local_backup_button")
                    ) {
                        Icon(Icons.Filled.Restore, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore File")
                    }
                }
            }
        }
    }

    if (inspectedBackup != null) {
        var restoreSelection by remember(inspectedBackup) { mutableStateOf(BackupSelection()) }
        AlertDialog(
            onDismissRequest = onDismissInspectedBackup,
            title = { Text("Selective Local Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Choose which categories from the local backup file to restore:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    BackupSelectionCheckboxes(
                        selection = restoreSelection,
                        onChange = { restoreSelection = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onConfirmRestore(restoreSelection) }) {
                    Text("Restore Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissInspectedBackup) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BackupSelectionCheckboxes(
    selection: BackupSelection,
    onChange: (BackupSelection) -> Unit
) {
    Column {
        CheckRow("Home-screen layout & pages", selection.includeHomeLayout) {
            onChange(selection.copy(includeHomeLayout = it))
        }
        CheckRow("App icons, names, tags & lock flags", selection.includeAppIcons) {
            onChange(selection.copy(includeAppIcons = it))
        }
        CheckRow("Wallpapers & daily album config", selection.includeWallpapers) {
            onChange(selection.copy(includeWallpapers = it))
        }
        CheckRow("Folders", selection.includeFolders) {
            onChange(selection.copy(includeFolders = it))
        }
        CheckRow("Gestures", selection.includeGestures) {
            onChange(selection.copy(includeGestures = it))
        }
        CheckRow("Themes, fonts & icon shapes", selection.includeThemes) {
            onChange(selection.copy(includeThemes = it))
        }
        CheckRow("Local profiles", selection.includeProfiles) {
            onChange(selection.copy(includeProfiles = it))
        }
        CheckRow("All launcher settings", selection.includeLauncherSettings) {
            onChange(selection.copy(includeLauncherSettings = it))
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun AboutSettingsSection(
    refreshRateHz: Int,
    battery: BatteryTelemetry,
    installedAppsCount: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingSectionHeader("SlatePad Native Tablet Launcher")
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SlatePad v1.0", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Built natively with Kotlin, Jetpack Compose, Room, DataStore, Android AppWidgetHost, BiometricPrompt, and Storage Access Framework. 100% local storage — zero cloud accounts, zero telemetry, zero cloud sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text("Device: ${Build.MANUFACTURER} ${Build.MODEL}", style = MaterialTheme.typography.bodySmall)
                Text("Android SDK: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall)
                Text("Active Display Refresh Rate: ${refreshRateHz} Hz", style = MaterialTheme.typography.bodySmall)
                Text("Discovered Installed Apps: $installedAppsCount", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Battery: ${battery.percent}% • Power Save Mode: ${if (battery.isPowerSaveMode) "Active" else "Off"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
