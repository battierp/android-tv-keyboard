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
    val FOCUS_ACCENT = stringPreferencesKey("focus_accent")
    val OVERLAY_OPACITY = stringPreferencesKey("overlay_opacity")
    val KEY_DENSITY = stringPreferencesKey("key_density")
    val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
    val ENABLE_QUICK_SHORTCUTS = booleanPreferencesKey("enable_quick_shortcuts")
    val SHOW_SHORTCUT_LEGEND = booleanPreferencesKey("show_shortcut_legend")
    val KEY_CLICK_SOUND = booleanPreferencesKey("key_click_sound")
    val GITHUB_REPO = stringPreferencesKey("github_repo")
  }

  val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { prefs ->
    KeyboardSettings(
      focusAccent = enumValueOfOrDefault(prefs[Keys.FOCUS_ACCENT], FocusAccent.CYAN),
      overlayOpacity = enumValueOfOrDefault(prefs[Keys.OVERLAY_OPACITY], OverlayOpacity.TRANSLUCENT),
      keyDensity = enumValueOfOrDefault(prefs[Keys.KEY_DENSITY], KeyDensity.STANDARD),
      showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
      enableQuickShortcuts = prefs[Keys.ENABLE_QUICK_SHORTCUTS] ?: true,
      showShortcutLegend = prefs[Keys.SHOW_SHORTCUT_LEGEND] ?: true,
      keyClickSound = prefs[Keys.KEY_CLICK_SOUND] ?: true,
      githubRepo = prefs[Keys.GITHUB_REPO].orEmpty(),
    )
  }

  suspend fun setFocusAccent(accent: FocusAccent) {
    context.keyboardDataStore.edit { it[Keys.FOCUS_ACCENT] = accent.name }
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

  suspend fun setEnableQuickShortcuts(enabled: Boolean) {
    context.keyboardDataStore.edit { it[Keys.ENABLE_QUICK_SHORTCUTS] = enabled }
  }

  suspend fun setShowShortcutLegend(enabled: Boolean) {
    context.keyboardDataStore.edit { it[Keys.SHOW_SHORTCUT_LEGEND] = enabled }
  }

  suspend fun setKeyClickSound(enabled: Boolean) {
    context.keyboardDataStore.edit { it[Keys.KEY_CLICK_SOUND] = enabled }
  }

  suspend fun setGithubRepo(repo: String) {
    context.keyboardDataStore.edit { it[Keys.GITHUB_REPO] = repo.trim() }
  }

  private inline fun <reified T : Enum<T>> enumValueOfOrDefault(value: String?, default: T): T {
    if (value == null) return default
    return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
  }
}
