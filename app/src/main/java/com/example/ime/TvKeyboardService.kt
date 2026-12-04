package com.example.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.keyboard.ImeActionLabel
import com.example.keyboard.KeyboardController
import com.example.keyboard.KeyboardOverlayUi
import com.example.keyboard.TextInputTarget
import com.example.ui.theme.LuminaKeysTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class TvKeyboardService : InputMethodService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val lifecycleOwner = ComposeInputMethodLifecycleOwner()
  private lateinit var preferencesRepository: KeyboardPreferencesRepository
  private lateinit var controller: KeyboardController
  private val settingsState = MutableStateFlow(KeyboardSettings())
  private var audioManager: AudioManager? = null
  private var currentEditorInfo: EditorInfo? = null

  override fun onCreate() {
    super.onCreate()
    lifecycleOwner.onCreate()
    preferencesRepository = KeyboardPreferencesRepository(applicationContext)
    controller = KeyboardController(serviceScope)
    audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    preferencesRepository.settingsFlow
      .onEach { updated ->
        settingsState.value = updated
        controller.settings = updated
      }
      .launchIn(serviceScope)
  }

  override fun onEvaluateFullscreenMode(): Boolean {
    // Keep the TV app behind the translucent keyboard visible
    return false
  }

  override fun onCreateInputView(): View {
    val composeView = ComposeView(this).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setViewTreeLifecycleOwner(lifecycleOwner)
      setViewTreeViewModelStoreOwner(lifecycleOwner)
      setViewTreeSavedStateRegistryOwner(lifecycleOwner)
      setContent {
        val uiState by controller.uiState.collectAsStateWithLifecycle()
        val settings by settingsState.collectAsStateWithLifecycle()
        LuminaKeysTheme {
          KeyboardOverlayUi(
            uiState = uiState,
            settings = settings,
            controller = controller,
          )
        }
      }
    }
    window?.window?.decorView?.let { decor ->
      decor.setViewTreeLifecycleOwner(lifecycleOwner)
      decor.setViewTreeViewModelStoreOwner(lifecycleOwner)
      decor.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
    }
    return composeView
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    currentEditorInfo = info
    lifecycleOwner.onStart()
    controller.attachTarget(
      target = ServiceInputTarget(),
      actionLabel = resolveImeActionLabel(info),
    )
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    controller.cancelPress()
    controller.dismissMiniPopup()
    lifecycleOwner.onStop()
    super.onFinishInputView(finishingInput)
  }

  override fun onDestroy() {
    controller.cancelPress()
    lifecycleOwner.onDestroy()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
    if (!isInputViewShown) {
      return super.onKeyDown(keyCode, event)
    }
    return when (keyCode) {
      KeyEvent.KEYCODE_DPAD_UP -> {
        if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
          controller.moveFocusUp()
        }
        true
      }
      KeyEvent.KEYCODE_DPAD_DOWN -> {
        if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
          controller.moveFocusDown()
        }
        true
      }
      KeyEvent.KEYCODE_DPAD_LEFT -> {
        if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
          controller.moveFocusLeft()
        }
        true
      }
      KeyEvent.KEYCODE_DPAD_RIGHT -> {
        if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
          controller.moveFocusRight()
        }
        true
      }
      KeyEvent.KEYCODE_DPAD_CENTER,
      KeyEvent.KEYCODE_ENTER,
      KeyEvent.KEYCODE_NUMPAD_ENTER -> {
        if (event.repeatCount == 0) {
          controller.onFocusedPressDown()
        }
        true
      }
      KeyEvent.KEYCODE_MEDIA_REWIND -> {
        if (event.repeatCount == 0) {
          controller.handleRemoteShortcut(KeyboardController.RemoteShortcut.DELETE_WORD)
        }
        true
      }
      KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
        if (event.repeatCount == 0) {
          controller.handleRemoteShortcut(KeyboardController.RemoteShortcut.QUICK_SPACE)
        }
        true
      }
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
        if (event.repeatCount == 0) {
          controller.handleRemoteShortcut(KeyboardController.RemoteShortcut.TOGGLE_CASE)
        }
        true
      }
      KeyEvent.KEYCODE_BACK -> {
        if (event.repeatCount == 0) {
          controller.handleBackPressed()
        }
        true
      }
      else -> super.onKeyDown(keyCode, event)
    }
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
    if (!isInputViewShown) {
      return super.onKeyUp(keyCode, event)
    }
    return when (keyCode) {
      KeyEvent.KEYCODE_DPAD_CENTER,
      KeyEvent.KEYCODE_ENTER,
      KeyEvent.KEYCODE_NUMPAD_ENTER -> {
        controller.onFocusedPressUp()
        true
      }
      KeyEvent.KEYCODE_DPAD_UP,
      KeyEvent.KEYCODE_DPAD_DOWN,
      KeyEvent.KEYCODE_DPAD_LEFT,
      KeyEvent.KEYCODE_DPAD_RIGHT,
      KeyEvent.KEYCODE_MEDIA_REWIND,
      KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
      KeyEvent.KEYCODE_BACK -> true
      else -> super.onKeyUp(keyCode, event)
    }
  }

  private fun resolveImeActionLabel(info: EditorInfo?): ImeActionLabel {
    val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
    return when (action) {
      EditorInfo.IME_ACTION_SEARCH -> ImeActionLabel.SEARCH
      EditorInfo.IME_ACTION_GO -> ImeActionLabel.GO
      EditorInfo.IME_ACTION_NEXT -> ImeActionLabel.NEXT
      EditorInfo.IME_ACTION_SEND -> ImeActionLabel.SEND
      EditorInfo.IME_ACTION_DONE -> ImeActionLabel.DONE
      else -> ImeActionLabel.ENTER
    }
  }

  private inner class ServiceInputTarget : TextInputTarget {
    override fun getTextBeforeCursor(length: Int): String {
      return currentInputConnection?.getTextBeforeCursor(length, 0)?.toString().orEmpty()
    }

    override fun commitText(text: String) {
      currentInputConnection?.commitText(text, 1)
    }

    override fun setComposingText(text: String) {
      currentInputConnection?.setComposingText(text, 1)
    }

    override fun finishComposingText() {
      currentInputConnection?.finishComposingText()
    }

    override fun deleteBeforeCursor(count: Int) {
      val ic = currentInputConnection ?: return
      val selected = ic.getSelectedText(0)
      if (!selected.isNullOrEmpty()) {
        ic.commitText("", 1)
      } else {
        ic.deleteSurroundingText(count, 0)
      }
    }

    override fun moveCursor(delta: Int) {
      val ic = currentInputConnection ?: return
      val extracted = ic.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)
      if (extracted != null && extracted.selectionStart >= 0) {
        val len = extracted.text?.length ?: 0
        val newPos = (extracted.selectionStart + delta).coerceIn(0, len)
        ic.setSelection(newPos, newPos)
      } else {
        val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        sendDownUpKeyEvents(keyCode)
      }
    }

    override fun performPrimaryAction() {
      val ic = currentInputConnection ?: return
      val action = (currentEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
      val noEnterAction = (currentEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
      if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
        ic.performEditorAction(action)
      } else {
        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
      }
    }

    override fun dismissKeyboard() {
      requestHideSelf(0)
    }

    override fun switchSystemKeyboard() {
      val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        if (!switchToNextInputMethod(false)) {
          imm.showInputMethodPicker()
        }
      } else {
        imm.showInputMethodPicker()
      }
    }

    override fun openCompanionSettings() {
      val intent = Intent(this@TvKeyboardService, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_SETTINGS)
      }
      startActivity(intent)
      requestHideSelf(0)
    }

    override fun playKeyClickSound() {
      audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.45f)
    }
  }
}
