package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.AudioQuality
import com.example.model.PlayerStyle
import com.example.model.RepeatMode
import com.example.model.ThemeAccent
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.waveDataStore: DataStore<Preferences> by preferencesDataStore(name = "wave_preferences")

data class LastPlaybackSnapshot(
    val trackId: String? = null,
    val positionMs: Long = 0L,
    val queueTrackIds: List<String> = emptyList(),
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 0.85f
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PLAYER_STYLE = stringPreferencesKey("player_style")
        val THEME_ACCENT = stringPreferencesKey("theme_accent")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")

        val DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val BIO = stringPreferencesKey("profile_bio")
        val AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val BANNER_PATH = stringPreferencesKey("profile_banner_path")
        val LISTENING_TIME_MS = longPreferencesKey("total_listening_time_ms")

        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val VOLUME = floatPreferencesKey("volume")
    }

    val settingsFlow: Flow<AppSettings> = context.waveDataStore.data.map { prefs ->
        AppSettings(
            playerStyle = prefs[Keys.PLAYER_STYLE]?.let {
                runCatching { PlayerStyle.valueOf(it) }.getOrNull()
            } ?: PlayerStyle.APPLE,
            themeAccent = prefs[Keys.THEME_ACCENT]?.let {
                runCatching { ThemeAccent.valueOf(it) }.getOrNull()
            } ?: ThemeAccent.MONOCHROME,
            audioQuality = prefs[Keys.AUDIO_QUALITY]?.let {
                runCatching { AudioQuality.valueOf(it) }.getOrNull()
            } ?: AudioQuality.HIGH,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true
        )
    }

    val profileFlow: Flow<UserProfile> = context.waveDataStore.data.map { prefs ->
        UserProfile(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Alex Rivera",
            bio = prefs[Keys.BIO] ?: "Late-night listener • Electronic, Indie & Ambient",
            avatarPath = prefs[Keys.AVATAR_PATH],
            bannerPath = prefs[Keys.BANNER_PATH]
        )
    }

    val listeningTimeMsFlow: Flow<Long> = context.waveDataStore.data.map { prefs ->
        prefs[Keys.LISTENING_TIME_MS] ?: 4_320_000L // seeded 1h 12m initial listening stats
    }

    val lastPlaybackSnapshotFlow: Flow<LastPlaybackSnapshot> = context.waveDataStore.data.map { prefs ->
        LastPlaybackSnapshot(
            trackId = prefs[Keys.LAST_TRACK_ID],
            positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            queueTrackIds = prefs[Keys.LAST_QUEUE_IDS]?.split(",")?.filter { it.isNotBlank() }.orEmpty(),
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE]?.let {
                runCatching { RepeatMode.valueOf(it) }.getOrNull()
            } ?: RepeatMode.OFF,
            volume = prefs[Keys.VOLUME] ?: 0.85f
        )
    }

    suspend fun getSnapshotOnce(): LastPlaybackSnapshot = lastPlaybackSnapshotFlow.first()

    suspend fun setPlayerStyle(style: PlayerStyle) {
        context.waveDataStore.edit { it[Keys.PLAYER_STYLE] = style.name }
    }

    suspend fun setThemeAccent(accent: ThemeAccent) {
        context.waveDataStore.edit { it[Keys.THEME_ACCENT] = accent.name }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.waveDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.waveDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun updateProfile(displayName: String, bio: String) {
        context.waveDataStore.edit {
            it[Keys.DISPLAY_NAME] = displayName.trim()
            it[Keys.BIO] = bio.trim()
        }
    }

    suspend fun updateAvatarPath(path: String?) {
        context.waveDataStore.edit {
            if (path == null) it.remove(Keys.AVATAR_PATH) else it[Keys.AVATAR_PATH] = path
        }
    }

    suspend fun updateBannerPath(path: String?) {
        context.waveDataStore.edit {
            if (path == null) it.remove(Keys.BANNER_PATH) else it[Keys.BANNER_PATH] = path
        }
    }

    suspend fun addListeningTime(deltaMs: Long) {
        if (deltaMs <= 0L) return
        context.waveDataStore.edit { prefs ->
            val current = prefs[Keys.LISTENING_TIME_MS] ?: 4_320_000L
            prefs[Keys.LISTENING_TIME_MS] = current + deltaMs
        }
    }

    suspend fun savePlaybackState(
        trackId: String?,
        positionMs: Long,
        queueTrackIds: List<String>,
        shuffleEnabled: Boolean,
        repeatMode: RepeatMode,
        volume: Float
    ) {
        context.waveDataStore.edit { prefs ->
            if (trackId != null) prefs[Keys.LAST_TRACK_ID] = trackId
            prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            prefs[Keys.LAST_QUEUE_IDS] = queueTrackIds.joinToString(",")
            prefs[Keys.SHUFFLE_ENABLED] = shuffleEnabled
            prefs[Keys.REPEAT_MODE] = repeatMode.name
            prefs[Keys.VOLUME] = volume.coerceIn(0f, 1f)
        }
    }
}
