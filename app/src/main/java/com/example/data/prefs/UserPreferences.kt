package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AspectMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "signaltv_prefs")

data class AppSettings(
    val darkTheme: Boolean = true,
    val hideGeoBlocked: Boolean = false,
    val hideNot247: Boolean = false,
    val hideNsfw: Boolean = true,
    val autoPlayLast: Boolean = false,
    val defaultAspectMode: AspectMode = AspectMode.FIT,
    val activePlaylistId: String = "iptv_org_featured",
    val lastChannelUrl: String? = null,
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val HIDE_GEO_BLOCKED = booleanPreferencesKey("hide_geo_blocked")
        val HIDE_NOT_247 = booleanPreferencesKey("hide_not_247")
        val HIDE_NSFW = booleanPreferencesKey("hide_nsfw")
        val AUTO_PLAY_LAST = booleanPreferencesKey("auto_play_last")
        val ASPECT_MODE = stringPreferencesKey("aspect_mode")
        val ACTIVE_PLAYLIST_ID = stringPreferencesKey("active_playlist_id")
        val LAST_CHANNEL_URL = stringPreferencesKey("last_channel_url")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            hideGeoBlocked = prefs[Keys.HIDE_GEO_BLOCKED] ?: false,
            hideNot247 = prefs[Keys.HIDE_NOT_247] ?: false,
            hideNsfw = prefs[Keys.HIDE_NSFW] ?: true,
            autoPlayLast = prefs[Keys.AUTO_PLAY_LAST] ?: false,
            defaultAspectMode = runCatching {
                AspectMode.valueOf(prefs[Keys.ASPECT_MODE] ?: AspectMode.FIT.name)
            }.getOrDefault(AspectMode.FIT),
            activePlaylistId = prefs[Keys.ACTIVE_PLAYLIST_ID] ?: "iptv_org_featured",
            lastChannelUrl = prefs[Keys.LAST_CHANNEL_URL],
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setHideGeoBlocked(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_GEO_BLOCKED] = enabled }
    }

    suspend fun setHideNot247(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_NOT_247] = enabled }
    }

    suspend fun setHideNsfw(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_NSFW] = enabled }
    }

    suspend fun setAutoPlayLast(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_LAST] = enabled }
    }

    suspend fun setDefaultAspectMode(mode: AspectMode) {
        context.dataStore.edit { it[Keys.ASPECT_MODE] = mode.name }
    }

    suspend fun setActivePlaylistId(playlistId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PLAYLIST_ID] = playlistId }
    }

    suspend fun setLastChannelUrl(url: String) {
        context.dataStore.edit { it[Keys.LAST_CHANNEL_URL] = url }
    }
}
