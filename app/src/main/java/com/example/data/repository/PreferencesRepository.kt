package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioQualityTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.globalMusicDataStore by preferencesDataStore(name = "global_music_prefs")

data class LocalPreferences(
    val darkMode: Boolean = true,
    val lyricsFontScale: Float = 1.0f,
    val preferredLanguage: String = "Telugu",
    val audioQuality: AudioQualityTier = AudioQualityTier.HIGH,
    val offlineSongIds: Set<String> = emptySet(),
    val gaplessEnabled: Boolean = true,
    val normalizeVolume: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LYRICS_FONT_SCALE = floatPreferencesKey("lyrics_font_scale")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val OFFLINE_SONG_IDS = stringSetPreferencesKey("offline_song_ids")
        val GAPLESS = booleanPreferencesKey("gapless_enabled")
        val NORMALIZE = booleanPreferencesKey("normalize_volume")
    }

    val preferencesFlow: Flow<LocalPreferences> = context.globalMusicDataStore.data.map { prefs ->
        val rawQuality = prefs[Keys.AUDIO_QUALITY] ?: AudioQualityTier.HIGH.key
        val tier = AudioQualityTier.entries.firstOrNull { it.key == rawQuality } ?: AudioQualityTier.HIGH
        LocalPreferences(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            lyricsFontScale = (prefs[Keys.LYRICS_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.6f),
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "Telugu",
            audioQuality = tier,
            offlineSongIds = prefs[Keys.OFFLINE_SONG_IDS] ?: emptySet(),
            gaplessEnabled = prefs[Keys.GAPLESS] ?: true,
            normalizeVolume = prefs[Keys.NORMALIZE] ?: false
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.globalMusicDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLyricsFontScale(scale: Float) {
        context.globalMusicDataStore.edit { it[Keys.LYRICS_FONT_SCALE] = scale.coerceIn(0.85f, 1.6f) }
    }

    suspend fun setPreferredLanguage(language: String) {
        context.globalMusicDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language }
    }

    suspend fun setAudioQuality(tier: AudioQualityTier) {
        context.globalMusicDataStore.edit { it[Keys.AUDIO_QUALITY] = tier.key }
    }

    suspend fun toggleOfflineSong(songId: String, saved: Boolean) {
        context.globalMusicDataStore.edit { prefs ->
            val current = prefs[Keys.OFFLINE_SONG_IDS]?.toMutableSet() ?: mutableSetOf()
            if (saved) current.add(songId) else current.remove(songId)
            prefs[Keys.OFFLINE_SONG_IDS] = current
        }
    }

    suspend fun setGaplessEnabled(enabled: Boolean) {
        context.globalMusicDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setNormalizeVolume(enabled: Boolean) {
        context.globalMusicDataStore.edit { it[Keys.NORMALIZE] = enabled }
    }
}
