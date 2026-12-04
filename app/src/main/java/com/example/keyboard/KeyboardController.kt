package com.example.keyboard

import com.example.data.KeyboardSettings
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Abstraction over Android's InputConnection or the Companion Playground input box so the
 * exact same D-pad keyboard controller drives both.
 */
interface TextInputTarget {
  fun getTextBeforeCursor(length: Int): String
  fun commitText(text: String)
  fun setComposingText(text: String)
  fun finishComposingText()
  fun deleteBeforeCursor(count: Int)
  fun moveCursor(delta: Int)
  fun performPrimaryAction()
  fun dismissKeyboard()
  fun openCompanionSettings()
  fun startOrStopVoiceInput()
  fun playKeyClickSound()
}

class KeyboardController(
  private val scope: CoroutineScope,
  private val dictionary: OfflineTrieDictionary = OfflineTrieDictionary(),
) {
  private val _uiState = MutableStateFlow(KeyboardUiState())
  val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

  var settings: KeyboardSettings = KeyboardSettings()
    set(value) {
      field = value
      refreshSuggestionsFromTarget()
    }

  private var target: TextInputTarget? = null
  private var holdJob: Job? = null
  private var bannerJob: Job? = null
  private var longPressTriggeredForCurrentPress = false
  private var preferredNormalizedX: Float? = null

  fun attachTarget(target: TextInputTarget, actionLabel: ImeActionLabel = ImeActionLabel.SEARCH) {
    this.target = target
    _uiState.update { state ->
      state.copy(
        imeActionLabel = actionLabel,
        miniPopup = null,
        activePressedKeyId = null,
        composingWord = "",
      )
    }
    syncComposingFromTarget()
  }

  fun syncComposingFromTarget() {
    val activeTarget = target ?: return
    val before = activeTarget.getTextBeforeCursor(32)
    val word = extractTrailingWord(before)
    val suggestions = if (settings.showSuggestions) {
      dictionary.suggest(word)
    } else {
      emptyList()
    }
    _uiState.update {
      it.copy(
        composingWord = word,
        suggestions = suggestions,
      )
    }
  }

  private fun refreshSuggestionsFromTarget() {
    val currentWord = _uiState.value.composingWord
    val suggestions = if (settings.showSuggestions) {
      dictionary.suggest(currentWord)
    } else {
      emptyList()
    }
    _uiState.update {
      it.copy(
        suggestions = suggestions,
        focusZone = if (!settings.showSuggestions && it.focusZone == FocusZone.SUGGESTIONS) {
          FocusZone.KEYS
        } else {
          it.focusZone
        },
      )
    }
  }

  fun moveFocusUp() {
    val state = _uiState.value
    val popup = state.miniPopup
    if (popup != null) {
      if (popup.columns < popup.options.size && popup.selectedIndex >= popup.columns) {
        _uiState.update {
          it.copy(miniPopup = popup.copy(selectedIndex = popup.selectedIndex - popup.columns))
        }
      } else {
        dismissMiniPopup()
      }
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      // Wrap to bottom row
      val targetRow = TvKeyboardLayout.rows.lastIndex
      val normX = preferredNormalizedX ?: 0.5f
      val targetCol = closestColForNormalizedX(targetRow, normX)
      _uiState.update {
        it.copy(focusZone = FocusZone.KEYS, focusedRow = targetRow, focusedCol = targetCol)
      }
      return
    }
    if (state.focusedRow == 0) {
      val count = topBarItemCount()
      if (count > 0) {
        val colX = normalizedCenterX(0, state.focusedCol)
        preferredNormalizedX = colX
        val mappedIdx = (colX * (count - 1)).toInt().coerceIn(0, count - 1)
        _uiState.update {
          it.copy(focusZone = FocusZone.SUGGESTIONS, focusedSuggestionIndex = mappedIdx)
        }
      } else {
        val targetRow = TvKeyboardLayout.rows.lastIndex
        val normX = preferredNormalizedX ?: normalizedCenterX(0, state.focusedCol)
        preferredNormalizedX = normX
        val targetCol = closestColForNormalizedX(targetRow, normX)
        _uiState.update {
          it.copy(focusZone = FocusZone.KEYS, focusedRow = targetRow, focusedCol = targetCol)
        }
      }
      return
    }
    val nextRow = state.focusedRow - 1
    val normX = preferredNormalizedX ?: normalizedCenterX(state.focusedRow, state.focusedCol)
    preferredNormalizedX = normX
    val nextCol = closestColForNormalizedX(nextRow, normX)
    _uiState.update { it.copy(focusedRow = nextRow, focusedCol = nextCol) }
  }

  fun moveFocusDown() {
    val state = _uiState.value
    val popup = state.miniPopup
    if (popup != null) {
      val nextIdx = popup.selectedIndex + popup.columns
      if (popup.columns < popup.options.size && nextIdx < popup.options.size) {
        _uiState.update {
          it.copy(miniPopup = popup.copy(selectedIndex = nextIdx))
        }
      } else {
        dismissMiniPopup()
      }
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      val normX = preferredNormalizedX ?: 0.25f
      val nextCol = closestColForNormalizedX(0, normX)
      _uiState.update {
        it.copy(focusZone = FocusZone.KEYS, focusedRow = 0, focusedCol = nextCol)
      }
      return
    }
    if (state.focusedRow >= TvKeyboardLayout.rows.lastIndex) {
      val count = topBarItemCount()
      if (count > 0) {
        _uiState.update {
          it.copy(
            focusZone = FocusZone.SUGGESTIONS,
            focusedSuggestionIndex = it.focusedSuggestionIndex.coerceIn(0, count - 1),
          )
        }
      } else {
        val nextCol = closestColForNormalizedX(0, preferredNormalizedX ?: 0.5f)
        _uiState.update { it.copy(focusedRow = 0, focusedCol = nextCol) }
      }
      return
    }
    val nextRow = state.focusedRow + 1
    val normX = preferredNormalizedX ?: normalizedCenterX(state.focusedRow, state.focusedCol)
    preferredNormalizedX = normX
    val nextCol = closestColForNormalizedX(nextRow, normX)
    _uiState.update { it.copy(focusedRow = nextRow, focusedCol = nextCol) }
  }

  fun moveFocusLeft() {
    val state = _uiState.value
    val popup = state.miniPopup
    if (popup != null) {
      val nextIdx = (popup.selectedIndex - 1 + popup.options.size) % popup.options.size
      _uiState.update { it.copy(miniPopup = popup.copy(selectedIndex = nextIdx)) }
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      val count = topBarItemCount()
      if (count > 0) {
        val nextIdx = (state.focusedSuggestionIndex - 1 + count) % count
        _uiState.update { it.copy(focusedSuggestionIndex = nextIdx) }
      }
      return
    }
    val row = TvKeyboardLayout.rows[state.focusedRow]
    val nextCol = (state.focusedCol - 1 + row.size) % row.size
    preferredNormalizedX = normalizedCenterX(state.focusedRow, nextCol)
    _uiState.update { it.copy(focusedCol = nextCol) }
  }

  fun moveFocusRight() {
    val state = _uiState.value
    val popup = state.miniPopup
    if (popup != null) {
      val nextIdx = (popup.selectedIndex + 1) % popup.options.size
      _uiState.update { it.copy(miniPopup = popup.copy(selectedIndex = nextIdx)) }
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      val count = topBarItemCount()
      if (count > 0) {
        val nextIdx = (state.focusedSuggestionIndex + 1) % count
        _uiState.update { it.copy(focusedSuggestionIndex = nextIdx) }
      }
      return
    }
    val row = TvKeyboardLayout.rows[state.focusedRow]
    val nextCol = (state.focusedCol + 1) % row.size
    preferredNormalizedX = normalizedCenterX(state.focusedRow, nextCol)
    _uiState.update { it.copy(focusedCol = nextCol) }
  }

  fun focusKeyAt(row: Int, col: Int) {
    val safeRow = row.coerceIn(0, TvKeyboardLayout.rows.lastIndex)
    val safeCol = col.coerceIn(0, TvKeyboardLayout.rows[safeRow].lastIndex)
    preferredNormalizedX = normalizedCenterX(safeRow, safeCol)
    _uiState.update {
      it.copy(
        focusZone = FocusZone.KEYS,
        focusedRow = safeRow,
        focusedCol = safeCol,
      )
    }
  }

  fun onFocusedPressDown() {
    val state = _uiState.value
    if (state.miniPopup != null) {
      // Confirm currently selected popup character on press down/up
      longPressTriggeredForCurrentPress = false
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      longPressTriggeredForCurrentPress = false
      return
    }
    onKeyPressDown(state.focusedRow, state.focusedCol)
  }

  fun onFocusedPressUp() {
    val state = _uiState.value
    val popup = state.miniPopup
    if (popup != null) {
      if (longPressTriggeredForCurrentPress) {
        // Long-press just opened the mini-popup; keep it open so the user can see and select
        longPressTriggeredForCurrentPress = false
        _uiState.update { it.copy(activePressedKeyId = null) }
      } else {
        // User tapped Center to confirm the selected popup item
        commitMiniPopupSelection(popup.selectedIndex)
      }
      return
    }
    if (state.focusZone == FocusZone.SUGGESTIONS) {
      activateTopBarItem(state.focusedSuggestionIndex)
      return
    }
    onKeyPressUp(state.focusedRow, state.focusedCol)
  }

  fun onKeyPressDown(row: Int, col: Int) {
    val key = TvKeyboardLayout.rows.getOrNull(row)?.getOrNull(col) ?: return
    focusKeyAt(row, col)
    longPressTriggeredForCurrentPress = false
    holdJob?.cancel()
    _uiState.update { it.copy(activePressedKeyId = key.id) }

    when (val action = key.action) {
      is KeyAction.Character -> {
        if (action.popupAlternates.isNotEmpty()) {
          holdJob = scope.launch {
            delay(380L)
            longPressTriggeredForCurrentPress = true
            playClickIfEnabled()
            _uiState.update {
              it.copy(
                miniPopup = MiniPopupState(
                  anchorRow = row,
                  anchorCol = col,
                  options = action.popupAlternates,
                  columns = action.popupAlternates.size.coerceAtLeast(1),
                  selectedIndex = 0,
                ),
              )
            }
          }
        }
      }
      KeyAction.Backspace -> {
        holdJob = scope.launch {
          delay(360L)
          longPressTriggeredForCurrentPress = true
          var repeatCount = 0
          while (true) {
            if (settings.enableQuickShortcuts && repeatCount >= 3) {
              deletePreviousWord()
              showShortcutMessage("Word deleted")
              break
            } else {
              performBackspace()
            }
            repeatCount++
            delay(110L)
          }
        }
      }
      KeyAction.Space -> {
        if (settings.enableQuickShortcuts) {
          holdJob = scope.launch {
            delay(420L)
            longPressTriggeredForCurrentPress = true
            performQuickSpaceShortcut()
          }
        }
      }
      KeyAction.CursorLeft -> {
        holdJob = scope.launch {
          delay(340L)
          longPressTriggeredForCurrentPress = true
          while (true) {
            performCursorMove(-1)
            delay(95L)
          }
        }
      }
      KeyAction.CursorRight -> {
        holdJob = scope.launch {
          delay(340L)
          longPressTriggeredForCurrentPress = true
          while (true) {
            performCursorMove(1)
            delay(95L)
          }
        }
      }
      else -> Unit
    }
  }

  fun onKeyPressUp(row: Int, col: Int) {
    holdJob?.cancel()
    holdJob = null
    val key = TvKeyboardLayout.rows.getOrNull(row)?.getOrNull(col)
    _uiState.update { it.copy(activePressedKeyId = null) }
    if (key == null) return

    if (longPressTriggeredForCurrentPress) {
      longPressTriggeredForCurrentPress = false
      return
    }
    triggerKeyAction(key, row, col)
  }

  fun cancelPress() {
    holdJob?.cancel()
    holdJob = null
    longPressTriggeredForCurrentPress = false
    _uiState.update { it.copy(activePressedKeyId = null) }
  }

  fun commitMiniPopupSelection(index: Int) {
    val popup = _uiState.value.miniPopup ?: return
    val chosen = popup.options.getOrNull(index) ?: return
    playClickIfEnabled()
    commitLiteralText(chosen)
    _uiState.update { it.copy(miniPopup = null, activePressedKeyId = null) }
  }

  fun dismissMiniPopup(): Boolean {
    if (_uiState.value.miniPopup == null) return false
    _uiState.update { it.copy(miniPopup = null, activePressedKeyId = null) }
    return true
  }

  fun handleBackPressed(): Boolean {
    if (dismissMiniPopup()) return true
    target?.dismissKeyboard()
    return true
  }

  fun handleRemoteShortcut(shortcut: RemoteShortcut) {
    if (!settings.enableQuickShortcuts) return
    when (shortcut) {
      RemoteShortcut.DELETE_WORD -> {
        deletePreviousWord()
        showShortcutMessage("Rewind: Deleted word")
      }
      RemoteShortcut.QUICK_SPACE -> {
        performQuickSpaceShortcut()
      }
      RemoteShortcut.TOGGLE_CASE -> {
        cycleShiftState()
        showShortcutMessage("Case: ${_uiState.value.shiftState.name.lowercase()}")
      }
    }
  }

  fun onSuggestionClicked(index: Int) {
    val suggestions = _uiState.value.suggestions
    val word = suggestions.getOrNull(index) ?: return
    applySuggestion(word)
  }

  fun onVoiceInputClicked() {
    playClickIfEnabled()
    target?.startOrStopVoiceInput()
  }

  fun setVoiceListening(listening: Boolean) {
    _uiState.update {
      it.copy(
        isVoiceListening = listening,
        shortcutBannerMessage = if (listening) "Listening..." else null,
      )
    }
  }

  fun commitVoiceResult(rawText: String) {
    val activeTarget = target
    val spoken = rawText.trim()
    if (spoken.isEmpty() || activeTarget == null) {
      setVoiceListening(false)
      return
    }
    activeTarget.finishComposingText()
    val before = activeTarget.getTextBeforeCursor(2)
    val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace()
    val toCommit = if (needsLeadingSpace) " $spoken" else spoken
    activeTarget.commitText(toCommit)
    _uiState.update {
      it.copy(
        isVoiceListening = false,
        composingWord = "",
        shortcutBannerMessage = null,
      )
    }
    syncComposingFromTarget()
  }

  fun showVoiceMessage(message: String) {
    _uiState.update { it.copy(isVoiceListening = false) }
    showShortcutMessage(message)
  }

  fun onSettingsClicked() {
    playClickIfEnabled()
    target?.openCompanionSettings()
  }

  private fun activateTopBarItem(index: Int) {
    val suggestionCount = if (settings.showSuggestions) _uiState.value.suggestions.size else 0
    if (index < suggestionCount) {
      onSuggestionClicked(index)
    }
  }

  private fun triggerKeyAction(key: KeySpec, row: Int, col: Int) {
    when (val action = key.action) {
      is KeyAction.Character -> {
        playClickIfEnabled()
        val text = when (_uiState.value.shiftState) {
          ShiftState.OFF -> action.lower
          ShiftState.SHIFT, ShiftState.CAPS_LOCK -> action.upper
        }
        commitCharacter(text)
      }
      is KeyAction.SymbolPicker -> {
        playClickIfEnabled()
        _uiState.update { state ->
          val alreadyOpenForKey = state.miniPopup?.anchorRow == row && state.miniPopup.anchorCol == col
          state.copy(
            miniPopup = if (alreadyOpenForKey) {
              null
            } else {
              MiniPopupState(
                anchorRow = row,
                anchorCol = col,
                options = action.options,
                columns = action.columns.coerceAtLeast(1),
                selectedIndex = 0,
              )
            },
          )
        }
      }
      KeyAction.VoiceInput -> onVoiceInputClicked()
      KeyAction.OpenSettings -> onSettingsClicked()
      KeyAction.CaseToggle -> {
        playClickIfEnabled()
        cycleShiftState()
      }
      KeyAction.Backspace -> performBackspace()
      KeyAction.CursorLeft -> performCursorMove(-1)
      KeyAction.CursorRight -> performCursorMove(1)
      KeyAction.Space -> {
        playClickIfEnabled()
        target?.finishComposingText()
        target?.commitText(" ")
        _uiState.update { it.copy(composingWord = "") }
        refreshSuggestionsFromTarget()
      }
      KeyAction.PrimaryAction -> {
        playClickIfEnabled()
        target?.finishComposingText()
        target?.performPrimaryAction()
        _uiState.update { it.copy(composingWord = "") }
      }
    }
  }

  private fun commitCharacter(charText: String) {
    val activeTarget = target ?: return
    val isWordChar = charText.length == 1 && (charText[0].isLetter() || charText[0] == '\'')
    if (isWordChar) {
      val nextComposing = _uiState.value.composingWord + charText
      activeTarget.setComposingText(nextComposing)
      val nextShift = if (_uiState.value.shiftState == ShiftState.SHIFT) {
        ShiftState.OFF
      } else {
        _uiState.value.shiftState
      }
      val nextSuggestions = if (settings.showSuggestions) {
        dictionary.suggest(nextComposing)
      } else {
        emptyList()
      }
      _uiState.update {
        it.copy(
          composingWord = nextComposing,
          shiftState = nextShift,
          suggestions = nextSuggestions,
        )
      }
    } else {
      activeTarget.finishComposingText()
      activeTarget.commitText(charText)
      val nextShift = if (_uiState.value.shiftState == ShiftState.SHIFT) {
        ShiftState.OFF
      } else {
        _uiState.value.shiftState
      }
      _uiState.update {
        it.copy(
          composingWord = "",
          shiftState = nextShift,
          suggestions = if (settings.showSuggestions) dictionary.suggest("") else emptyList(),
        )
      }
    }
  }

  private fun commitLiteralText(text: String) {
    target?.finishComposingText()
    target?.commitText(text)
    val nextShift = if (_uiState.value.shiftState == ShiftState.SHIFT) {
      ShiftState.OFF
    } else {
      _uiState.value.shiftState
    }
    _uiState.update {
      it.copy(
        composingWord = "",
        shiftState = nextShift,
        suggestions = if (settings.showSuggestions) dictionary.suggest("") else emptyList(),
      )
    }
  }

  private fun applySuggestion(word: String) {
    val activeTarget = target ?: return
    playClickIfEnabled()
    val currentComposing = _uiState.value.composingWord
    if (currentComposing.isNotEmpty()) {
      activeTarget.setComposingText(word)
      activeTarget.finishComposingText()
      activeTarget.commitText(" ")
    } else {
      activeTarget.commitText("$word ")
    }
    _uiState.update {
      it.copy(
        composingWord = "",
        focusZone = FocusZone.KEYS,
        focusedRow = 1,
        suggestions = if (settings.showSuggestions) dictionary.suggest("") else emptyList(),
      )
    }
  }

  private fun performBackspace() {
    val activeTarget = target ?: return
    playClickIfEnabled()
    val currentComposing = _uiState.value.composingWord
    if (currentComposing.isNotEmpty()) {
      val trimmed = currentComposing.dropLast(1)
      if (trimmed.isEmpty()) {
        activeTarget.setComposingText("")
        activeTarget.finishComposingText()
      } else {
        activeTarget.setComposingText(trimmed)
      }
      val nextSuggestions = if (settings.showSuggestions) {
        dictionary.suggest(trimmed)
      } else {
        emptyList()
      }
      _uiState.update {
        it.copy(composingWord = trimmed, suggestions = nextSuggestions)
      }
    } else {
      activeTarget.deleteBeforeCursor(1)
      syncComposingFromTarget()
    }
  }

  private fun deletePreviousWord() {
    val activeTarget = target ?: return
    playClickIfEnabled()
    val currentComposing = _uiState.value.composingWord
    if (currentComposing.isNotEmpty()) {
      activeTarget.setComposingText("")
      activeTarget.finishComposingText()
      _uiState.update {
        it.copy(
          composingWord = "",
          suggestions = if (settings.showSuggestions) dictionary.suggest("") else emptyList(),
        )
      }
      return
    }
    val before = activeTarget.getTextBeforeCursor(40)
    if (before.isEmpty()) return
    var deleteCount = 0
    var idx = before.length - 1
    while (idx >= 0 && before[idx].isWhitespace()) {
      deleteCount++
      idx--
    }
    while (idx >= 0 && !before[idx].isWhitespace()) {
      deleteCount++
      idx--
    }
    if (deleteCount > 0) {
      activeTarget.deleteBeforeCursor(deleteCount)
      syncComposingFromTarget()
    }
  }

  private fun performQuickSpaceShortcut() {
    val activeTarget = target ?: return
    playClickIfEnabled()
    val state = _uiState.value
    if (state.composingWord.isNotEmpty() && settings.showSuggestions && state.suggestions.isNotEmpty()) {
      val topWord = state.suggestions.first()
      applySuggestion(topWord)
      showShortcutMessage("Auto-completed \"$topWord\"")
    } else {
      val before = activeTarget.getTextBeforeCursor(2)
      if (before.isNotEmpty() && before.last().isLetterOrDigit()) {
        activeTarget.commitText(". ")
        showShortcutMessage("Quick sentence (. )")
      } else {
        activeTarget.commitText(" ")
        showShortcutMessage("Quick space")
      }
      syncComposingFromTarget()
    }
  }

  private fun performCursorMove(delta: Int) {
    val activeTarget = target ?: return
    playClickIfEnabled()
    activeTarget.finishComposingText()
    activeTarget.moveCursor(delta)
    syncComposingFromTarget()
  }

  private fun cycleShiftState() {
    _uiState.update { state ->
      val next = when (state.shiftState) {
        ShiftState.OFF -> ShiftState.SHIFT
        ShiftState.SHIFT -> ShiftState.CAPS_LOCK
        ShiftState.CAPS_LOCK -> ShiftState.OFF
      }
      state.copy(shiftState = next)
    }
  }

  private fun playClickIfEnabled() {
    if (settings.keyClickSound) {
      target?.playKeyClickSound()
    }
  }

  private fun showShortcutMessage(msg: String) {
    bannerJob?.cancel()
    _uiState.update { it.copy(shortcutBannerMessage = msg) }
    bannerJob = scope.launch {
      delay(1400L)
      _uiState.update { it.copy(shortcutBannerMessage = null) }
    }
  }

  private fun topBarItemCount(): Int {
    return if (settings.showSuggestions) _uiState.value.suggestions.size else 0
  }

  private fun normalizedCenterX(rowIdx: Int, colIdx: Int): Float {
    val row = TvKeyboardLayout.rows[rowIdx]
    val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
    var prefix = 0f
    for (i in 0 until colIdx) {
      prefix += row[i].weight
    }
    val center = prefix + row[colIdx].weight / 2f
    return center / totalWeight
  }

  private fun closestColForNormalizedX(rowIdx: Int, targetX: Float): Int {
    val row = TvKeyboardLayout.rows[rowIdx]
    var bestCol = 0
    var bestDist = Float.MAX_VALUE
    for (i in row.indices) {
      val dist = abs(normalizedCenterX(rowIdx, i) - targetX)
      if (dist < bestDist) {
        bestDist = dist
        bestCol = i
      }
    }
    return bestCol
  }

  private fun extractTrailingWord(beforeCursor: String): String {
    if (beforeCursor.isEmpty()) return ""
    var idx = beforeCursor.length - 1
    while (idx >= 0 && (beforeCursor[idx].isLetter() || beforeCursor[idx] == '\'')) {
      idx--
    }
    return beforeCursor.substring(idx + 1)
  }

  enum class RemoteShortcut {
    DELETE_WORD,
    QUICK_SPACE,
    TOGGLE_CASE,
  }
}
