package com.example.ime

import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.keyboard.ImeActionLabel
import com.example.keyboard.KeyboardController
import com.example.keyboard.KeyboardOverlayUi
import com.example.keyboard.TextInputTarget
import com.example.ui.theme.LuminaKeysTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class TvKeyboardService : InputMethodService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val lifecycleOwner = ComposeInputMethodLifecycleOwner()
  private lateinit var preferencesRepository: KeyboardPreferencesRepository
  private lateinit var controller: KeyboardController
  private val settingsState = MutableStateFlow(KeyboardSettings())
  private var inputComposeView: ComposeView? = null
  private var currentEditorInfo: EditorInfo? = null
  private var speechRecognizer: SpeechRecognizer? = null
  private var isListeningVoice = false
  private val mainHandler = Handler(Looper.getMainLooper())
  private var consumedBackForPopup = false
  private var holdInterceptorUntilKeyUpCode: Int? = null
  private var popupKeyInterceptorDialog: Dialog? = null
  private var registeredDialogBackCallback: OnBackInvokedCallback? = null
  private val releaseHeldInterceptorRunnable = Runnable {
    holdInterceptorUntilKeyUpCode = null
    if (controller.uiState.value.miniPopup == null) {
      dismissPopupKeyInterceptorDialog()
    }
  }

  override fun onCreate() {
    setTheme(R.style.Theme_LuminaKeys_Ime)
    super.onCreate()
    lifecycleOwner.onCreate()
    preferencesRepository = KeyboardPreferencesRepository(applicationContext)
    controller = KeyboardController(serviceScope)

    preferencesRepository.settingsFlow
      .onEach { updated ->
        settingsState.value = updated
        controller.settings = updated
        inputComposeView?.requestLayout()
      }
      .launchIn(serviceScope)

    controller.uiState
      .map { it.miniPopup != null }
      .distinctUntilChanged()
      .onEach { popupActive ->
        updatePopupBackInterceptor(popupActive)
      }
      .launchIn(serviceScope)
  }

  override fun onEvaluateFullscreenMode(): Boolean {
    // Keep the TV app behind the translucent keyboard visible
    return false
  }

  override fun onCreateInputView(): View {
    val composeView = ComposeView(this).apply {
      setBackgroundColor(Color.TRANSPARENT)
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
    inputComposeView = composeView
    window?.window?.decorView?.let { decor ->
      decor.setViewTreeLifecycleOwner(lifecycleOwner)
      decor.setViewTreeViewModelStoreOwner(lifecycleOwner)
      decor.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
    }
    ensureTransparentImeWindow()
    return composeView
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    ensureTransparentImeWindow()
    currentEditorInfo = info
    lifecycleOwner.onStart()
    controller.attachTarget(
      target = ServiceInputTarget(),
      actionLabel = resolveImeActionLabel(info),
    )
  }

  override fun onWindowShown() {
    super.onWindowShown()
    ensureTransparentImeWindow()
    updatePopupBackInterceptor(controller.uiState.value.miniPopup != null)
  }

  override fun onWindowHidden() {
    forceClearPopupKeyInterceptor()
    super.onWindowHidden()
  }

  private fun updatePopupBackInterceptor(popupActive: Boolean) {
    if (popupActive) {
      mainHandler.removeCallbacks(releaseHeldInterceptorRunnable)
      holdInterceptorUntilKeyUpCode = null
      showPopupKeyInterceptorDialog()
    } else if (holdInterceptorUntilKeyUpCode == null) {
      dismissPopupKeyInterceptorDialog()
    }
  }

  /**
   * Play Store's Leanback SearchEditText intercepts KEYCODE_BACK in onKeyPreIme() on the client
   * window before InputMethodService.onKeyDown() sees it. Using a 1x1 focusable transparent
   * sub-window Dialog (TYPE_APPLICATION_ATTACHED_DIALOG + FLAG_ALT_FOCUSABLE_IM, matching AOSP
   * InputMethodService's options dialog pattern) captures hardware key and Back events directly in
   * our IME layer while keeping the IME InputConnection alive and untouched.
   * Crucially, when a key ACTION_DOWN dismisses the popup, we hold the dialog until ACTION_UP of
   * that key is also consumed so KEYCODE_BACK ACTION_UP never leaks back to Play Store.
   */
  private fun showPopupKeyInterceptorDialog() {
    if (popupKeyInterceptorDialog?.isShowing == true) return
    val anchor = inputComposeView ?: return
    if (!anchor.isAttachedToWindow || anchor.windowToken == null) return

    val interceptorView = View(this).apply {
      isFocusable = true
      isFocusableInTouchMode = true
      setBackgroundColor(Color.TRANSPARENT)
      layoutParams = ViewGroup.LayoutParams(1, 1)
    }

    val dialog = object : Dialog(this, R.style.Theme_LuminaKeys_Ime) {
      override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        when (event.action) {
          KeyEvent.ACTION_DOWN -> when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
              if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
                controller.moveFocusUp()
              }
              return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
              if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
                if (controller.uiState.value.miniPopup != null) {
                  val hadPopupBefore = true
                  controller.moveFocusDown()
                  if (hadPopupBefore && controller.uiState.value.miniPopup == null) {
                    holdInterceptorForKeyUp(code)
                  }
                }
              }
              return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
              if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
                if (controller.uiState.value.miniPopup != null) {
                  controller.moveFocusLeft()
                  if (controller.uiState.value.miniPopup == null) {
                    holdInterceptorForKeyUp(code)
                  }
                }
              }
              return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
              if (event.repeatCount == 0 || event.repeatCount % 2 == 0) {
                if (controller.uiState.value.miniPopup != null) {
                  controller.moveFocusRight()
                  if (controller.uiState.value.miniPopup == null) {
                    holdInterceptorForKeyUp(code)
                  }
                }
              }
              return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
              if (event.repeatCount == 0) {
                controller.onFocusedPressDown()
              }
              return true
            }
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE -> {
              if (event.repeatCount == 0 && controller.uiState.value.miniPopup != null) {
                holdInterceptorForKeyUp(code)
                controller.dismissMiniPopup()
              }
              return true
            }
            else -> return super.dispatchKeyEvent(event)
          }
          KeyEvent.ACTION_UP -> when (code) {
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
              controller.onFocusedPressUp()
              if (controller.uiState.value.miniPopup == null && holdInterceptorUntilKeyUpCode == null) {
                dismissPopupKeyInterceptorDialog()
              }
              return true
            }
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
              if (holdInterceptorUntilKeyUpCode == code) {
                releaseHeldInterceptorNow()
              }
              return true
            }
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE -> {
              if (holdInterceptorUntilKeyUpCode == code || holdInterceptorUntilKeyUpCode == null) {
                if (controller.uiState.value.miniPopup != null) {
                  controller.dismissMiniPopup()
                }
                releaseHeldInterceptorNow()
              }
              return true
            }
            else -> return super.dispatchKeyEvent(event)
          }
          else -> return super.dispatchKeyEvent(event)
        }
      }
    }

    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    dialog.setCancelable(false)
    dialog.setCanceledOnTouchOutside(false)
    dialog.setContentView(interceptorView)

    val win = dialog.window ?: return
    win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    win.setFormat(PixelFormat.TRANSLUCENT)
    win.clearFlags(
      WindowManager.LayoutParams.FLAG_DIM_BEHIND or
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    )
    win.setDimAmount(0f)
    win.addFlags(
      WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
        WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
    )
    val lp = win.attributes
    lp.token = anchor.windowToken
    lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
    lp.width = 1
    lp.height = 1
    lp.gravity = Gravity.BOTTOM or Gravity.START
    win.attributes = lp

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val backCallback = OnBackInvokedCallback {
        mainHandler.removeCallbacks(releaseHeldInterceptorRunnable)
        holdInterceptorUntilKeyUpCode = null
        controller.dismissMiniPopup()
        dismissPopupKeyInterceptorDialog()
      }
      registeredDialogBackCallback = backCallback
      runCatching {
        win.onBackInvokedDispatcher.registerOnBackInvokedCallback(
          OnBackInvokedDispatcher.PRIORITY_OVERLAY,
          backCallback,
        )
      }
    }

    popupKeyInterceptorDialog = dialog
    runCatching {
      dialog.show()
      interceptorView.requestFocus()
    }.onFailure {
      cleanupDialogBackCallback(dialog)
      popupKeyInterceptorDialog = null
    }
  }

  private fun holdInterceptorForKeyUp(keyCode: Int) {
    holdInterceptorUntilKeyUpCode = keyCode
    mainHandler.removeCallbacks(releaseHeldInterceptorRunnable)
    mainHandler.postDelayed(releaseHeldInterceptorRunnable, 450L)
  }

  private fun releaseHeldInterceptorNow() {
    mainHandler.removeCallbacks(releaseHeldInterceptorRunnable)
    holdInterceptorUntilKeyUpCode = null
    if (controller.uiState.value.miniPopup == null) {
      dismissPopupKeyInterceptorDialog()
    }
  }

  private fun forceClearPopupKeyInterceptor() {
    mainHandler.removeCallbacks(releaseHeldInterceptorRunnable)
    holdInterceptorUntilKeyUpCode = null
    dismissPopupKeyInterceptorDialog()
  }

  private fun cleanupDialogBackCallback(dialog: Dialog) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val cb = registeredDialogBackCallback ?: return
      registeredDialogBackCallback = null
      runCatching {
        dialog.window?.onBackInvokedDispatcher?.unregisterOnBackInvokedCallback(cb)
      }
    }
  }

  private fun dismissPopupKeyInterceptorDialog() {
    val dialog = popupKeyInterceptorDialog ?: return
    popupKeyInterceptorDialog = null
    cleanupDialogBackCallback(dialog)
    if (dialog.isShowing) {
      runCatching { dialog.dismiss() }
    }
  }

  override fun onComputeInsets(outInsets: Insets) {
    super.onComputeInsets(outInsets)
    val decor = window?.window?.decorView
    val decorWidth = decor?.width ?: 0
    val decorHeight = decor?.height ?: 0
    if (decorHeight <= 0 || decorWidth <= 0) {
      return
    }

    // Float as a true translucent overlay over the full underlying TV app window (like Play Store)
    // so Android never shrinks or crops the app window above the keyboard and leaves black bars
    // behind or on the left/right sides.
    outInsets.contentTopInsets = decorHeight
    outInsets.visibleTopInsets = decorHeight

    val composeView = inputComposeView
    if (composeView != null && composeView.height > 0) {
      val settings = settingsState.value
      val contentScale = settings.keyDensity.contentScale
      val requiredAboveRow0Dp = 38f * contentScale + 19f
      val panelAboveRow0Dp = 8f + if (settings.showSuggestions) 39f else 0f
      val headroomDp = (requiredAboveRow0Dp - panelAboveRow0Dp).coerceAtLeast(0f)
      val headroomPx = if (controller.uiState.value.miniPopup != null) {
        0
      } else {
        (headroomDp * resources.displayMetrics.density).roundToInt()
      }

      val loc = IntArray(2)
      composeView.getLocationInWindow(loc)
      val panelWidthPx = (decorWidth * settings.keyDensity.widthFraction).roundToInt()
      val leftPx = ((decorWidth - panelWidthPx) / 2).coerceAtLeast(0)
      val topPx = (loc[1] + headroomPx).coerceIn(0, decorHeight)
      val bottomPx = (loc[1] + composeView.height).coerceIn(topPx, decorHeight)
      outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
      outInsets.touchableRegion.set(leftPx, topPx, leftPx + panelWidthPx, bottomPx)
    }
  }

  private fun ensureTransparentImeWindow() {
    window?.window?.let { win ->
      win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
      win.setFormat(PixelFormat.TRANSLUCENT)
      win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
      win.setDimAmount(0f)
      win.decorView.setBackgroundColor(Color.TRANSPARENT)
    }
    var current: View? = inputComposeView
    while (current != null) {
      current.setBackgroundColor(Color.TRANSPARENT)
      current = current.parent as? View
    }
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    consumedBackForPopup = false
    forceClearPopupKeyInterceptor()
    stopVoiceRecognition(resetUi = true)
    controller.cancelPress()
    controller.dismissMiniPopup()
    lifecycleOwner.onStop()
    super.onFinishInputView(finishingInput)
  }

  override fun onDestroy() {
    forceClearPopupKeyInterceptor()
    stopVoiceRecognition(resetUi = false)
    speechRecognizer?.destroy()
    speechRecognizer = null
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
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
        if (event.repeatCount == 0) {
          controller.handleRemoteShortcut(KeyboardController.RemoteShortcut.TOGGLE_CASE)
        }
        true
      }
      KeyEvent.KEYCODE_BACK -> {
        if (event.repeatCount == 0 && controller.dismissMiniPopup()) {
          consumedBackForPopup = true
          true
        } else if (consumedBackForPopup) {
          true
        } else {
          super.onKeyDown(keyCode, event)
        }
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
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> true
      KeyEvent.KEYCODE_BACK -> {
        if (consumedBackForPopup) {
          consumedBackForPopup = false
          true
        } else {
          super.onKeyUp(keyCode, event)
        }
      }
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

    override fun openCompanionSettings() {
      val intent = Intent(this@TvKeyboardService, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_SETTINGS)
      }
      startActivity(intent)
      requestHideSelf(0)
    }

    override fun startOrStopVoiceInput() {
      if (isListeningVoice) {
        stopVoiceRecognition(resetUi = true)
        return
      }
      val hasMicPermission = ContextCompat.checkSelfPermission(
        this@TvKeyboardService,
        Manifest.permission.RECORD_AUDIO,
      ) == PackageManager.PERMISSION_GRANTED
      if (!hasMicPermission) {
        controller.showVoiceMessage("Allow microphone permission")
        val intent = Intent(this@TvKeyboardService, MainActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
        }
        startActivity(intent)
        requestHideSelf(0)
        return
      }
      startVoiceRecognition()
    }
  }

  private fun startVoiceRecognition() {
    if (!SpeechRecognizer.isRecognitionAvailable(this)) {
      controller.showVoiceMessage("Voice input unavailable on this device")
      return
    }
    try {
      val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
        speechRecognizer = it
      }
      recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
          isListeningVoice = true
          controller.setVoiceListening(true)
        }

        override fun onBeginningOfSpeech() {
          isListeningVoice = true
          controller.setVoiceListening(true)
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
          controller.setVoiceListening(false)
        }

        override fun onError(error: Int) {
          isListeningVoice = false
          val msg = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission required"
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice network error"
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
            else -> "Voice input stopped"
          }
          controller.showVoiceMessage(msg)
        }

        override fun onResults(results: Bundle?) {
          isListeningVoice = false
          val recognized = results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            .orEmpty()
          if (recognized.isNotBlank()) {
            controller.commitVoiceResult(recognized)
          } else {
            controller.showVoiceMessage("No speech detected")
          }
        }

        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
      })

      val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
      }
      isListeningVoice = true
      controller.setVoiceListening(true)
      recognizer.startListening(recognizerIntent)
    } catch (_: Exception) {
      isListeningVoice = false
      controller.showVoiceMessage("Unable to start voice input")
    }
  }

  private fun stopVoiceRecognition(resetUi: Boolean) {
    isListeningVoice = false
    runCatching { speechRecognizer?.cancel() }
    if (resetUi) {
      controller.setVoiceListening(false)
    }
  }
}
