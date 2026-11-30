package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mediavibe_prefs")

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val accentStyle: AccentStyle = AccentStyle.CYAN_NEON,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val showHiddenFiles: Boolean = false,
  val hardwareDecoding: Boolean = true,
  val autoRotateVideo: Boolean = true,
  val compactLayout: Boolean = false,
  val autoFetchPosters: Boolean = true,
  val eqPreset: String = "Normal",
  val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
  val bassBoostEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_STYLE = stringPreferencesKey("accent_style")
    val LANGUAGE = stringPreferencesKey("language")
    val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_files")
    val HARDWARE_DECODE = booleanPreferencesKey("hardware_decoding")
    val AUTO_ROTATE = booleanPreferencesKey("auto_rotate_video")
    val COMPACT_LAYOUT = booleanPreferencesKey("compact_layout")
    val AUTO_POSTERS = booleanPreferencesKey("auto_fetch_posters")
    val EQ_PRESET = stringPreferencesKey("eq_preset")
    val EQ_BANDS = stringPreferencesKey("eq_bands")
    val BASS_BOOST = booleanPreferencesKey("bass_boost_enabled")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    val themeMode = prefs[Keys.THEME_MODE]?.let { name ->
      ThemeMode.entries.firstOrNull { it.name == name }
    } ?: ThemeMode.DARK

    val accentStyle = prefs[Keys.ACCENT_STYLE]?.let { name ->
      AccentStyle.entries.firstOrNull { it.name == name }
    } ?: AccentStyle.CYAN_NEON

    val language = prefs[Keys.LANGUAGE]?.let { name ->
      AppLanguage.entries.firstOrNull { it.name == name }
    } ?: AppLanguage.ENGLISH

    val eqBands = prefs[Keys.EQ_BANDS]
      ?.split(",")
      ?.mapNotNull { it.toFloatOrNull() }
      ?.takeIf { it.size == 5 }
      ?: listOf(0f, 0f, 0f, 0f, 0f)

    UserPreferences(
      themeMode = themeMode,
      accentStyle = accentStyle,
      language = language,
      showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
      hardwareDecoding = prefs[Keys.HARDWARE_DECODE] ?: true,
      autoRotateVideo = prefs[Keys.AUTO_ROTATE] ?: true,
      compactLayout = prefs[Keys.COMPACT_LAYOUT] ?: false,
      autoFetchPosters = prefs[Keys.AUTO_POSTERS] ?: true,
      eqPreset = prefs[Keys.EQ_PRESET] ?: "Normal",
      eqBands = eqBands,
      bassBoostEnabled = prefs[Keys.BASS_BOOST] ?: false
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAccentStyle(style: AccentStyle) {
    context.dataStore.edit { it[Keys.ACCENT_STYLE] = style.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setShowHiddenFiles(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHOW_HIDDEN] = enabled }
  }

  suspend fun setHardwareDecoding(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HARDWARE_DECODE] = enabled }
  }

  suspend fun setAutoRotateVideo(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_ROTATE] = enabled }
  }

  suspend fun setCompactLayout(enabled: Boolean) {
    context.dataStore.edit { it[Keys.COMPACT_LAYOUT] = enabled }
  }

  suspend fun setAutoFetchPosters(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_POSTERS] = enabled }
  }

  suspend fun saveEqualizer(preset: String, bands: List<Float>, bassBoost: Boolean) {
    context.dataStore.edit {
      it[Keys.EQ_PRESET] = preset
      it[Keys.EQ_BANDS] = bands.joinToString(",")
      it[Keys.BASS_BOOST] = bassBoost
    }
  }
}
