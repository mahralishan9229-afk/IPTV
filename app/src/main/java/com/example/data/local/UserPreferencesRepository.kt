package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ali_shan_iptv_prefs"
)

data class PlayerPreferences(
    val showWatermark: Boolean = true,
    val autoPlayNextOnError: Boolean = false,
    val defaultResizeMode: Int = 0, // 0=Fit, 1=Fill, 2=Zoom
    val useGridView: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SHOW_WATERMARK = booleanPreferencesKey("show_watermark")
        val AUTO_PLAY_NEXT_ON_ERROR = booleanPreferencesKey("auto_play_next_on_error")
        val DEFAULT_RESIZE_MODE = intPreferencesKey("default_resize_mode")
        val USE_GRID_VIEW = booleanPreferencesKey("use_grid_view")
    }

    val preferences: Flow<PlayerPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        PlayerPreferences(
            showWatermark = prefs[Keys.SHOW_WATERMARK] ?: true,
            autoPlayNextOnError = prefs[Keys.AUTO_PLAY_NEXT_ON_ERROR] ?: false,
            defaultResizeMode = prefs[Keys.DEFAULT_RESIZE_MODE] ?: 0,
            useGridView = prefs[Keys.USE_GRID_VIEW] ?: false
        )
    }

    suspend fun setShowWatermark(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SHOW_WATERMARK] = enabled }
    }

    suspend fun setDefaultResizeMode(mode: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_RESIZE_MODE] = mode }
    }

    suspend fun setUseGridView(useGrid: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.USE_GRID_VIEW] = useGrid }
    }
}
