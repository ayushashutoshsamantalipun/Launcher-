package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LauncherSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "slatepad_settings")

class SettingsRepository(private val context: Context) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val settingsAdapter = moshi.adapter(LauncherSettings::class.java)
    private val keySettingsJson = stringPreferencesKey("launcher_settings_json")

    val settingsFlow: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[keySettingsJson]
        if (raw.isNullOrBlank()) {
            LauncherSettings()
        } else {
            runCatching { settingsAdapter.fromJson(raw) }.getOrNull() ?: LauncherSettings()
        }
    }

    suspend fun getSettingsOnce(): LauncherSettings = settingsFlow.first()

    suspend fun saveSettings(settings: LauncherSettings) {
        val json = settingsAdapter.toJson(settings)
        context.settingsDataStore.edit { prefs ->
            prefs[keySettingsJson] = json
        }
    }

    fun toJson(settings: LauncherSettings): String = settingsAdapter.toJson(settings)

    fun fromJson(json: String): LauncherSettings? =
        runCatching { settingsAdapter.fromJson(json) }.getOrNull()
}
