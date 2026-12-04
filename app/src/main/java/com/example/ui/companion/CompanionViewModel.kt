package com.example.ui.companion

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FocusAccent
import com.example.data.KeyDensity
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.ime.TvKeyboardService
import com.example.keyboard.ImeActionLabel
import com.example.keyboard.KeyboardController
import com.example.keyboard.TextInputTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanionStatusUiState(
  val isImeEnabled: Boolean = false,
  val isImeDefault: Boolean = false,
  val hasHardwareKeyboard: Boolean = false,
  val settingsFallbackNotice: Boolean = false,
  val playgroundValue: TextFieldValue = TextFieldValue(""),
  val playgroundSubmittedText: String? = null,
  val systemTestText: String = "",
  val dpadCaptureActive: Boolean = false,
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = KeyboardPreferencesRepository(application.applicationContext)
  private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  private val imm = application.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

  val settings: StateFlow<KeyboardSettings> = repository.settingsFlow
    .onEach { updated -> playgroundController.settings = updated }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = KeyboardSettings(),
    )

  private val _statusState = MutableStateFlow(CompanionStatusUiState())
  val statusState: StateFlow<CompanionStatusUiState> = _statusState.asStateFlow()

  val playgroundController = KeyboardController(viewModelScope)

  private var composingRange: IntRange? = null
  private var onNavigateToSettings: (() -> Unit)? = null

  init {
    playgroundController.attachTarget(PlaygroundInputTarget(), ImeActionLabel.SEARCH)
    refreshSystemImeStatus()
  }

  fun bindNavigationCallbacks(openSettings: () -> Unit) {
    onNavigateToSettings = openSettings
  }

  fun refreshSystemImeStatus() {
    val context = getApplication<Application>()
    val myComponent = ComponentName(context, TvKeyboardService::class.java)
    val myShortId = myComponent.flattenToShortString()
    val myFullId = myComponent.flattenToString()

    val enabledList = imm?.enabledInputMethodList.orEmpty()
    val isEnabled = enabledList.any { info ->
      info.id == myShortId || info.id == myFullId || info.component == myComponent
    }

    val defaultIme = runCatching {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    }.getOrNull()
    val isDefault = defaultIme == myShortId || defaultIme == myFullId

    val config = context.resources.configuration
    val hasPhysicalKeyboard = config.keyboard != Configuration.KEYBOARD_NOKEYS &&
      config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO

    _statusState.update {
      it.copy(
        isImeEnabled = isEnabled,
        isImeDefault = isDefault,
        hasHardwareKeyboard = hasPhysicalKeyboard,
      )
    }
  }

  fun openSystemKeyboardSettings(context: Context) {
    val imeIntent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(imeIntent)
      _statusState.update { it.copy(settingsFallbackNotice = false) }
    } catch (_: ActivityNotFoundException) {
      val fallback = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(fallback) }
      _statusState.update { it.copy(settingsFallbackNotice = true) }
    }
  }

  fun showSystemKeyboardPicker() {
    imm?.showInputMethodPicker()
  }

  fun setDpadCaptureActive(active: Boolean) {
    _statusState.update { it.copy(dpadCaptureActive = active) }
  }

  fun clearPlayground() {
    composingRange = null
    _statusState.update {
      it.copy(playgroundValue = TextFieldValue(""), playgroundSubmittedText = null)
    }
    playgroundController.syncComposingFromTarget()
  }

  fun updateSystemTestText(value: String) {
    _statusState.update { it.copy(systemTestText = value) }
  }

  fun setFocusAccent(accent: FocusAccent) {
    viewModelScope.launch { repository.setFocusAccent(accent) }
  }

  fun setOverlayOpacity(opacity: OverlayOpacity) {
    viewModelScope.launch { repository.setOverlayOpacity(opacity) }
  }

  fun setKeyDensity(density: KeyDensity) {
    viewModelScope.launch { repository.setKeyDensity(density) }
  }

  fun setShowSuggestions(enabled: Boolean) {
    viewModelScope.launch { repository.setShowSuggestions(enabled) }
  }

  fun setEnableQuickShortcuts(enabled: Boolean) {
    viewModelScope.launch { repository.setEnableQuickShortcuts(enabled) }
  }

  fun setShowShortcutLegend(enabled: Boolean) {
    viewModelScope.launch { repository.setShowShortcutLegend(enabled) }
  }

  fun setKeyClickSound(enabled: Boolean) {
    viewModelScope.launch { repository.setKeyClickSound(enabled) }
  }

  private inner class PlaygroundInputTarget : TextInputTarget {
    override fun getTextBeforeCursor(length: Int): String {
      val value = _statusState.value.playgroundValue
      val caret = value.selection.start.coerceIn(0, value.text.length)
      val start = (caret - length).coerceAtLeast(0)
      return value.text.substring(start, caret)
    }

    override fun commitText(text: String) {
      _statusState.update { state ->
        val current = state.playgroundValue
        val range = composingRange
        val newText: String
        val newCursor: Int
        if (range != null && range.first >= 0 && range.last < current.text.length) {
          newText = current.text.substring(0, range.first) + text +
            current.text.substring(range.last + 1)
          newCursor = range.first + text.length
        } else {
          val selStart = current.selection.min.coerceIn(0, current.text.length)
          val selEnd = current.selection.max.coerceIn(0, current.text.length)
          newText = current.text.substring(0, selStart) + text + current.text.substring(selEnd)
          newCursor = selStart + text.length
        }
        composingRange = null
        state.copy(
          playgroundValue = TextFieldValue(
            text = newText,
            selection = TextRange(newCursor),
          ),
          playgroundSubmittedText = null,
        )
      }
    }

    override fun setComposingText(text: String) {
      _statusState.update { state ->
        val current = state.playgroundValue
        val range = composingRange
        val start: Int
        val endExclusive: Int
        if (range != null && range.first >= 0 && range.last < current.text.length) {
          start = range.first
          endExclusive = range.last + 1
        } else {
          start = current.selection.min.coerceIn(0, current.text.length)
          endExclusive = current.selection.max.coerceIn(0, current.text.length)
        }
        val newText = current.text.substring(0, start) + text + current.text.substring(endExclusive)
        val newCursor = start + text.length
        composingRange = if (text.isNotEmpty()) start until newCursor else null
        state.copy(
          playgroundValue = TextFieldValue(
            text = newText,
            selection = TextRange(newCursor),
          ),
          playgroundSubmittedText = null,
        )
      }
    }

    override fun finishComposingText() {
      composingRange = null
    }

    override fun deleteBeforeCursor(count: Int) {
      composingRange = null
      _statusState.update { state ->
        val current = state.playgroundValue
        val selStart = current.selection.min.coerceIn(0, current.text.length)
        val selEnd = current.selection.max.coerceIn(0, current.text.length)
        if (selStart != selEnd) {
          val newText = current.text.removeRange(selStart, selEnd)
          state.copy(playgroundValue = TextFieldValue(newText, TextRange(selStart)))
        } else {
          val deleteStart = (selStart - count).coerceAtLeast(0)
          val newText = current.text.removeRange(deleteStart, selStart)
          state.copy(playgroundValue = TextFieldValue(newText, TextRange(deleteStart)))
        }
      }
    }

    override fun moveCursor(delta: Int) {
      composingRange = null
      _statusState.update { state ->
        val current = state.playgroundValue
        val newPos = (current.selection.start + delta).coerceIn(0, current.text.length)
        state.copy(playgroundValue = current.copy(selection = TextRange(newPos)))
      }
    }

    override fun performPrimaryAction() {
      composingRange = null
      _statusState.update { state ->
        state.copy(playgroundSubmittedText = state.playgroundValue.text)
      }
    }

    override fun dismissKeyboard() {
      _statusState.update { it.copy(dpadCaptureActive = false) }
    }

    override fun switchSystemKeyboard() {
      showSystemKeyboardPicker()
    }

    override fun openCompanionSettings() {
      onNavigateToSettings?.invoke()
    }

    override fun playKeyClickSound() {
      audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.4f)
    }
  }
}
