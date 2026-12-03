package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.EqPreset
import com.example.data.model.RepeatModeState
import com.example.data.model.VisualizerStyle
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonivraDataStore by preferencesDataStore(name = "sonivra_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DYNAMIC_ARTWORK_COLORS = booleanPreferencesKey("dynamic_artwork_colors")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val MUSIC_GRID_LAYOUT = booleanPreferencesKey("music_grid_layout")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val TREBLE_BOOST = intPreferencesKey("treble_boost")
        val PREFER_EMBEDDED_ARTWORK = booleanPreferencesKey("prefer_embedded_artwork")
        val DETECT_DUPLICATES = booleanPreferencesKey("detect_duplicates")
        val AUTO_SCAN_MEDIA_STORE = booleanPreferencesKey("auto_scan_media_store")
        val MIN_TRACK_DURATION_SEC = intPreferencesKey("min_track_duration_sec")
        val VIDEO_PLAYBACK_SPEED = floatPreferencesKey("video_playback_speed")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val SUBTITLE_FONT_SIZE = intPreferencesKey("subtitle_font_size")
        val VIDEO_GESTURES_ENABLED = booleanPreferencesKey("video_gestures_enabled")
        val RESUME_VIDEO_PLAYBACK = booleanPreferencesKey("resume_video_playback")
        val LYRICS_FONT_SIZE = intPreferencesKey("lyrics_font_size")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val settingsFlow: Flow<AppSettings> = context.sonivraDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: listOf(0, 0, 0, 0, 0)

        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.AMOLED,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() } ?: AccentPreset.EMERALD_PULSE,
            dynamicArtworkColors = prefs[Keys.DYNAMIC_ARTWORK_COLORS] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 2).coerceIn(2, 3),
            musicGridLayout = prefs[Keys.MUSIC_GRID_LAYOUT] ?: false,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SECONDS] ?: 0).coerceIn(0, 12),
            resumePlayback = prefs[Keys.RESUME_PLAYBACK] ?: true,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE]?.let { runCatching { RepeatModeState.valueOf(it) }.getOrNull() } ?: RepeatModeState.OFF,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = prefs[Keys.EQ_PRESET]?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() } ?: EqPreset.NORMAL,
            eqBandLevelsMb = rawBands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 0).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 0).coerceIn(0, 1000),
            trebleBoostLevel = (prefs[Keys.TREBLE_BOOST] ?: 0).coerceIn(-600, 600),
            preferEmbeddedArtwork = prefs[Keys.PREFER_EMBEDDED_ARTWORK] ?: true,
            detectDuplicates = prefs[Keys.DETECT_DUPLICATES] ?: false,
            autoScanMediaStore = prefs[Keys.AUTO_SCAN_MEDIA_STORE] ?: true,
            minTrackDurationSec = (prefs[Keys.MIN_TRACK_DURATION_SEC] ?: 5).coerceIn(0, 120),
            videoPlaybackSpeed = (prefs[Keys.VIDEO_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            subtitleFontSizeSp = (prefs[Keys.SUBTITLE_FONT_SIZE] ?: 16).coerceIn(12, 28),
            videoGesturesEnabled = prefs[Keys.VIDEO_GESTURES_ENABLED] ?: true,
            resumeVideoPlayback = prefs[Keys.RESUME_VIDEO_PLAYBACK] ?: true,
            lyricsFontSizeSp = (prefs[Keys.LYRICS_FONT_SIZE] ?: 20).coerceIn(14, 30),
            visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { runCatching { VisualizerStyle.valueOf(it) }.getOrNull() } ?: VisualizerStyle.SPECTRUM_BARS,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "System Default"
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) = context.sonivraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun updateAccentPreset(preset: AccentPreset) = context.sonivraDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    suspend fun updateDynamicArtworkColors(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.DYNAMIC_ARTWORK_COLORS] = enabled }
    suspend fun updateGridColumns(cols: Int) = context.sonivraDataStore.edit { it[Keys.GRID_COLUMNS] = cols.coerceIn(2, 3) }
    suspend fun updateMusicGridLayout(grid: Boolean) = context.sonivraDataStore.edit { it[Keys.MUSIC_GRID_LAYOUT] = grid }
    suspend fun updateGaplessPlayback(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled }
    suspend fun updateCrossfadeSeconds(seconds: Int) = context.sonivraDataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    suspend fun updateResumePlayback(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.RESUME_PLAYBACK] = enabled }
    suspend fun updateShuffle(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    suspend fun updateRepeatMode(mode: RepeatModeState) = context.sonivraDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    suspend fun updateEqEnabled(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    suspend fun updateEqPreset(preset: EqPreset, bands: List<Int>) = context.sonivraDataStore.edit {
        it[Keys.EQ_PRESET] = preset.name
        it[Keys.EQ_BANDS] = bands.joinToString(",")
    }
    suspend fun updateBassBoost(strength: Int) = context.sonivraDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    suspend fun updateVirtualizer(strength: Int) = context.sonivraDataStore.edit { it[Keys.VIRTUALIZER] = strength.coerceIn(0, 1000) }
    suspend fun updateTrebleBoost(level: Int) = context.sonivraDataStore.edit { it[Keys.TREBLE_BOOST] = level.coerceIn(-600, 600) }
    suspend fun updatePreferEmbeddedArtwork(prefer: Boolean) = context.sonivraDataStore.edit { it[Keys.PREFER_EMBEDDED_ARTWORK] = prefer }
    suspend fun updateDetectDuplicates(detect: Boolean) = context.sonivraDataStore.edit { it[Keys.DETECT_DUPLICATES] = detect }
    suspend fun updateAutoScanMediaStore(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.AUTO_SCAN_MEDIA_STORE] = enabled }
    suspend fun updateMinTrackDurationSec(sec: Int) = context.sonivraDataStore.edit { it[Keys.MIN_TRACK_DURATION_SEC] = sec.coerceIn(0, 120) }
    suspend fun updateVideoSpeed(speed: Float) = context.sonivraDataStore.edit { it[Keys.VIDEO_PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    suspend fun updateSubtitlesEnabled(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    suspend fun updateSubtitleFontSize(sizeSp: Int) = context.sonivraDataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp.coerceIn(12, 28) }
    suspend fun updateVideoGestures(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.VIDEO_GESTURES_ENABLED] = enabled }
    suspend fun updateResumeVideo(enabled: Boolean) = context.sonivraDataStore.edit { it[Keys.RESUME_VIDEO_PLAYBACK] = enabled }
    suspend fun updateLyricsFontSize(sizeSp: Int) = context.sonivraDataStore.edit { it[Keys.LYRICS_FONT_SIZE] = sizeSp.coerceIn(14, 30) }
    suspend fun updateVisualizerStyle(style: VisualizerStyle) = context.sonivraDataStore.edit { it[Keys.VISUALIZER_STYLE] = style.name }
    suspend fun updateAppLanguage(language: String) = context.sonivraDataStore.edit { it[Keys.APP_LANGUAGE] = language }
}
