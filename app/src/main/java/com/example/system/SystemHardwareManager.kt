package com.example.system

import android.app.Activity
import android.app.KeyguardManager
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.CancellationSignal
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.model.BatteryTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class SystemHardwareManager(private val context: Context) {

    private var torchOn = false
    private val cameraManager: CameraManager? =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = callbackFlow {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

        fun readNow(batteryIntent: Intent? = null): BatteryTelemetry {
            val intent = batteryIntent ?: context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val powerSave = powerManager?.isPowerSaveMode ?: false
            return BatteryTelemetry(
                percent = ((level * 100f) / scale).toInt().coerceIn(0, 100),
                isCharging = charging,
                isPowerSaveMode = powerSave
            )
        }

        trySend(readNow())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent else null
                trySend(readNow(batteryIntent))
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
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

    fun isDeviceSecured(): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun authenticateUser(
        activity: Activity?,
        title: String,
        subtitle: String,
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit,
        onLaunchKeyguardFallback: (Intent) -> Unit
    ) {
        if (activity == null) {
            onError("Activity unavailable for authentication")
            return
        }
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km == null || !km.isDeviceSecure) {
            onError("Set a screen lock PIN, pattern, or fingerprint in Android Settings to secure locked apps.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()

                prompt.authenticate(
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(activity),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onAuthenticated()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            onError(errString?.toString() ?: "Authentication canceled")
                        }
                    }
                )
            }.onFailure {
                onError("Biometric prompt failed: ${it.localizedMessage}")
            }
        } else {
            @Suppress("DEPRECATION")
            val intent = km.createConfirmDeviceCredentialIntent(title, subtitle)
            if (intent != null) {
                onLaunchKeyguardFallback(intent)
            } else {
                onError("Device credential verification unavailable")
            }
        }
    }

    fun toggleFlashlight(): Pair<Boolean, String> {
        val cm = cameraManager ?: return false to "Camera flashlight unavailable on this device"
        return runCatching {
            val camId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to "No flash hardware detected on this tablet"
            torchOn = !torchOn
            cm.setTorchMode(camId, torchOn)
            torchOn to if (torchOn) "Flashlight enabled" else "Flashlight off"
        }.getOrElse {
            false to "Flashlight unavailable: ${it.localizedMessage ?: "restricted"}"
        }
    }

    fun isTorchEnabled(): Boolean = torchOn

    fun openWifiSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
    }

    fun openBluetoothSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openDisplaySettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSecuritySettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openAssistant(): Boolean {
        val assist = Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val voice = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(assist); true }.getOrElse {
            runCatching { context.startActivity(voice); true }.getOrDefault(false)
        }
    }

    fun expandSystemQuickSettings(): Boolean {
        return runCatching {
            val sbService = context.getSystemService("statusbar") ?: return false
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = runCatching { clazz.getMethod("expandSettingsPanel") }.getOrNull()
                ?: clazz.getMethod("expandNotificationsPanel")
            method.invoke(sbService)
            true
        }.getOrDefault(false)
    }

    suspend fun applySystemWallpaperFromUri(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return@withContext false
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                bmp.recycle()
                true
            } ?: false
        }.getOrDefault(false)
    }

    suspend fun applySystemWallpaperFromDrawable(resId: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return@withContext false
            wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
            bmp.recycle()
            true
        }.getOrDefault(false)
    }

    fun playFeedbackSound(enabled: Boolean, globalMute: Boolean, volume: Float, isSwish: Boolean = false) {
        if (!enabled || globalMute || volume <= 0.01f) return
        runCatching {
            val volInt = (volume.coerceIn(0.05f, 1f) * 80).toInt()
            val tone = if (isSwish) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
            val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, volInt)
            tg.startTone(tone, if (isSwish) 45 else 25)
        }
    }

    fun getDisplayRefreshRateHz(activity: Activity?): Int {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity?.display?.refreshRate?.toInt() ?: 60
            } else {
                @Suppress("DEPRECATION")
                activity?.windowManager?.defaultDisplay?.refreshRate?.toInt() ?: 60
            }
        }.getOrDefault(60)
    }
}
