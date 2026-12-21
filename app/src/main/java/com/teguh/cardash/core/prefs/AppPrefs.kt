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
        val USE_RASTER_MAP = booleanPreferencesKey("use_raster_map")
        val MAP_STYLE = stringPreferencesKey("map_style") // voyager | dark | light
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

    val useRasterMap: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.USE_RASTER_MAP] ?: true
    }

    val mapStyle: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.MAP_STYLE] ?: "voyager"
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
        context.dataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun setUseRasterMap(raster: Boolean) {
        context.dataStore.edit { it[Keys.USE_RASTER_MAP] = raster }
    }

    suspend fun setMapStyle(style: String) {
        context.dataStore.edit { it[Keys.MAP_STYLE] = style }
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
