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

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "lumina_keys_prefs"
)

class KeyboardPreferencesRepository(private val context: Context) {

  private object Keys {
    val KEY_TEXT_COLOR = stringPreferencesKey("key_text_color")
    val OVERLAY_OPACITY = stringPreferencesKey("overlay_opacity")
    val KEY_DENSITY = stringPreferencesKey("key_density")
    val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
  }

  val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { prefs ->
    KeyboardSettings(
      keyTextColor = enumValueOfOrDefault(prefs[Keys.KEY_TEXT_COLOR], KeyTextColor.CRISP_WHITE),
      overlayOpacity = enumValueOfOrDefault(prefs[Keys.OVERLAY_OPACITY], OverlayOpacity.TRANSLUCENT),
      keyDensity = enumValueOfOrDefault(prefs[Keys.KEY_DENSITY], KeyDensity.STANDARD),
      showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
    )
  }

  suspend fun setKeyTextColor(color: KeyTextColor) {
    context.keyboardDataStore.edit { it[Keys.KEY_TEXT_COLOR] = color.name }
  }

  suspend fun setOverlayOpacity(opacity: OverlayOpacity) {
    context.keyboardDataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.name }
  }

  suspend fun setKeyDensity(density: KeyDensity) {
    context.keyboardDataStore.edit { it[Keys.KEY_DENSITY] = density.name }
  }

  suspend fun setShowSuggestions(enabled: Boolean) {
    context.keyboardDataStore.edit { it[Keys.SHOW_SUGGESTIONS] = enabled }
  }

  private inline fun <reified T : Enum<T>> enumValueOfOrDefault(value: String?, default: T): T {
    if (value == null) return default
    return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
  }
}
