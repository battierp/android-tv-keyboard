package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "lumina_keys_prefs"
)

class KeyboardPreferencesRepository(private val context: Context) {

  private val cachePrefs by lazy {
    context.applicationContext.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
  }

  private object Keys {
    val KEY_TEXT_COLOR = stringPreferencesKey("key_text_color")
    val OVERLAY_OPACITY = stringPreferencesKey("overlay_opacity")
    val KEY_DENSITY = stringPreferencesKey("key_density")
    val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
  }

  fun cachedSettings(): KeyboardSettings {
    return KeyboardSettings(
      keyTextColor = enumValueOfOrDefault(
        cachePrefs.getString(CACHE_KEY_TEXT_COLOR, null),
        KeyTextColor.CRISP_WHITE,
      ),
      overlayOpacity = enumValueOfOrDefault(
        cachePrefs.getString(CACHE_OVERLAY_OPACITY, null),
        OverlayOpacity.SOLID,
      ),
      keyDensity = enumValueOfOrDefault(
        cachePrefs.getString(CACHE_KEY_DENSITY, null),
        KeyDensity.STANDARD,
      ),
      showSuggestions = cachePrefs.getBoolean(CACHE_SHOW_SUGGESTIONS, false),
    )
  }

  val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { prefs ->
    KeyboardSettings(
      keyTextColor = enumValueOfOrDefault(prefs[Keys.KEY_TEXT_COLOR], KeyTextColor.CRISP_WHITE),
      overlayOpacity = enumValueOfOrDefault(prefs[Keys.OVERLAY_OPACITY], OverlayOpacity.SOLID),
      keyDensity = enumValueOfOrDefault(prefs[Keys.KEY_DENSITY], KeyDensity.STANDARD),
      showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: false,
    )
  }.onEach { settings ->
    writeCache(settings)
  }

  suspend fun setKeyTextColor(color: KeyTextColor) {
    cachePrefs.edit().putString(CACHE_KEY_TEXT_COLOR, color.name).apply()
    context.keyboardDataStore.edit { it[Keys.KEY_TEXT_COLOR] = color.name }
  }

  suspend fun setOverlayOpacity(opacity: OverlayOpacity) {
    cachePrefs.edit().putString(CACHE_OVERLAY_OPACITY, opacity.name).apply()
    context.keyboardDataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.name }
  }

  suspend fun setKeyDensity(density: KeyDensity) {
    cachePrefs.edit().putString(CACHE_KEY_DENSITY, density.name).apply()
    context.keyboardDataStore.edit { it[Keys.KEY_DENSITY] = density.name }
  }

  suspend fun setShowSuggestions(enabled: Boolean) {
    cachePrefs.edit().putBoolean(CACHE_SHOW_SUGGESTIONS, enabled).apply()
    context.keyboardDataStore.edit { it[Keys.SHOW_SUGGESTIONS] = enabled }
  }

  private fun writeCache(settings: KeyboardSettings) {
    cachePrefs.edit()
      .putString(CACHE_KEY_TEXT_COLOR, settings.keyTextColor.name)
      .putString(CACHE_OVERLAY_OPACITY, settings.overlayOpacity.name)
      .putString(CACHE_KEY_DENSITY, settings.keyDensity.name)
      .putBoolean(CACHE_SHOW_SUGGESTIONS, settings.showSuggestions)
      .apply()
  }

  private inline fun <reified T : Enum<T>> enumValueOfOrDefault(value: String?, default: T): T {
    if (value == null) return default
    return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
  }

  private companion object {
    const val CACHE_PREFS_NAME = "lumina_keys_prefs_cache"
    const val CACHE_KEY_TEXT_COLOR = "key_text_color"
    const val CACHE_OVERLAY_OPACITY = "overlay_opacity"
    const val CACHE_KEY_DENSITY = "key_density"
    const val CACHE_SHOW_SUGGESTIONS = "show_suggestions"
  }
}
