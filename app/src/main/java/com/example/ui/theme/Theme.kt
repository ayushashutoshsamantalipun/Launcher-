package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.LauncherSettings
import com.example.data.model.ThemeMode
import java.util.Calendar

fun resolveIsDarkTheme(
    settings: LauncherSettings,
    systemDark: Boolean,
    sunriseHour: Float = 6.5f,
    sunsetHour: Float = 19.0f
): Boolean {
    val cal = Calendar.getInstance()
    val currentHourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    return when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.CUSTOM -> settings.customThemeDarkBase
        ThemeMode.AUTO_SCHEDULE -> {
            val start = settings.autoDarkStartHour
            val end = settings.autoDarkEndHour
            if (start < end) {
                currentHourFloat >= start && currentHourFloat < end
            } else {
                currentHourFloat >= start || currentHourFloat < end
            }
        }
        ThemeMode.AUTO_SUNRISE_SUNSET -> {
            currentHourFloat < sunriseHour || currentHourFloat >= sunsetHour
        }
        ThemeMode.SYSTEM -> systemDark
    }
}

private fun slateDarkScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFF04141A),
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFE0F7FA),
    secondary = WarmAmber,
    onSecondary = Color(0xFF1F1400),
    secondaryContainer = WarmAmber.copy(alpha = 0.22f),
    onSecondaryContainer = Color(0xFFFFF3D6),
    tertiary = EmeraldMint,
    background = SlateMidnight,
    onBackground = Color(0xFFF1F5F9),
    surface = SlateSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = SlateOutline
)

private fun slateAmoledScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFF001417),
    primaryContainer = accent.copy(alpha = 0.20f),
    onPrimaryContainer = Color(0xFFE0F7FA),
    secondary = WarmAmber,
    onSecondary = Color(0xFF1A1000),
    tertiary = EmeraldMint,
    background = AmoledBlack,
    onBackground = Color(0xFFF8FAFC),
    surface = AmoledSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = AmoledSurfaceHigh,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF262D3D)
)

private fun slateLightScheme(accent: Color): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.16f),
    onPrimaryContainer = InkSlate,
    secondary = DeepTeal,
    onSecondary = Color.White,
    tertiary = WarmAmber,
    background = CeramicCanvas,
    onBackground = InkSlate,
    surface = CeramicSurface,
    onSurface = InkSlate,
    surfaceVariant = CeramicSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFCBD5E1)
)

@Composable
fun SlatePadTheme(
    settings: LauncherSettings,
    sunriseHour: Float = 6.5f,
    sunsetHour: Float = 19.0f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val isDark = resolveIsDarkTheme(settings, systemDark, sunriseHour, sunsetHour)
    val accentColor = remember(settings.customAccentArgb) { Color(settings.customAccentArgb) }

    val colorScheme = when {
        settings.themeMode == ThemeMode.AMOLED -> slateAmoledScheme(accentColor)
        settings.themeMode == ThemeMode.CUSTOM -> {
            val baseSurface = Color(settings.customSurfaceArgb)
            if (isDark) {
                slateDarkScheme(accentColor).copy(
                    background = baseSurface,
                    surface = baseSurface
                )
            } else {
                slateLightScheme(accentColor).copy(
                    background = baseSurface,
                    surface = baseSurface
                )
            }
        }
        settings.useMaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> slateDarkScheme(accentColor)
        else -> slateLightScheme(accentColor)
    }

    val fontFamily = remember(settings.fontId, settings.customFontPath) {
        resolveLauncherFontFamily(settings.fontId, settings.customFontPath)
    }
    val typography = remember(fontFamily) { buildLauncherTypography(fontFamily) }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}
