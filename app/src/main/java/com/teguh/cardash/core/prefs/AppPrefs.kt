package com.teguh.cardash.core.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cardash_prefs")

enum class AppMode {
    UNSET,
    HEAD_UNIT,
    PHONE
}

class AppPrefs(private val context: Context) {
    private object Keys {
        val APP_MODE = stringPreferencesKey("app_mode")
        val HU_IP = stringPreferencesKey("hu_ip")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode") // light | dark | auto
        val MAP_STYLE = stringPreferencesKey("map_style")   // dark_matter | voyager | osm
        val AUTO_ZOOM = booleanPreferencesKey("auto_zoom")
        val SHOW_SPEEDOMETER = booleanPreferencesKey("show_speedometer")
        val CARTO_API_KEY = stringPreferencesKey("carto_api_key")
        val NORTH_UP = booleanPreferencesKey("north_up")
        val SPEED_LIMIT_WARN = intPreferencesKey("speed_limit_warn")
    }

    val appMode: Flow<AppMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.APP_MODE]) {
            AppMode.HEAD_UNIT.name -> AppMode.HEAD_UNIT
            AppMode.PHONE.name -> AppMode.PHONE
            else -> AppMode.UNSET
        }
    }

    val huIp: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.HU_IP] ?: "172.23.36.10"
    }

    val darkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: true
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: if (prefs[Keys.DARK_MODE] == false) "light" else "dark"
    }

    val mapStyle: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[Keys.MAP_STYLE] ?: "dark_matter"
        if (saved == "dark" || saved == "light") "dark_matter" else saved
    }

    val autoZoom: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_ZOOM] ?: true
    }

    val showSpeedometer: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SHOW_SPEEDOMETER] ?: true
    }

    val cartoApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CARTO_API_KEY] ?: ""
    }

    val northUp: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NORTH_UP] ?: true
    }

    val speedLimitWarn: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.SPEED_LIMIT_WARN] ?: 80
    }

    suspend fun setAppMode(mode: AppMode) {
        context.dataStore.edit { it[Keys.APP_MODE] = mode.name }
    }

    suspend fun setHuIp(ip: String) {
        context.dataStore.edit { it[Keys.HU_IP] = ip.trim().substringBefore(":") }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.dataStore.edit {
            it[Keys.DARK_MODE] = dark
            it[Keys.THEME_MODE] = if (dark) "dark" else "light"
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = mode
            if (mode == "dark") it[Keys.DARK_MODE] = true
            else if (mode == "light") it[Keys.DARK_MODE] = false
        }
    }

    suspend fun setMapStyle(style: String) {
        context.dataStore.edit { it[Keys.MAP_STYLE] = style }
    }

    suspend fun setAutoZoom(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ZOOM] = enabled }
    }

    suspend fun setShowSpeedometer(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SPEEDOMETER] = show }
    }

    suspend fun setCartoApiKey(key: String) {
        context.dataStore.edit { it[Keys.CARTO_API_KEY] = key.trim() }
    }

    suspend fun setNorthUp(northUp: Boolean) {
        context.dataStore.edit { it[Keys.NORTH_UP] = northUp }
    }

    suspend fun setSpeedLimitWarn(limit: Int) {
        context.dataStore.edit { it[Keys.SPEED_LIMIT_WARN] = limit }
    }
}
