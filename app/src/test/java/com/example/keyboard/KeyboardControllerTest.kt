package com.example.keyboard

import com.example.data.KeyDensity
import com.example.data.KeyTextColor
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KeyboardControllerTest {

  private class FakeTextTarget : TextInputTarget {
    val buffer = StringBuilder()
    var cursor: Int = 0
    var actionPerformed: Boolean = false
    var voiceInvocations: Int = 0
    var settingsOpened: Int = 0

    override fun getTextBeforeCursor(length: Int): String {
      val start = (cursor - length).coerceAtLeast(0)
      return buffer.substring(start, cursor)
    }

    override fun commitText(text: String) {
      buffer.insert(cursor, text)
      cursor += text.length
    }

    override fun setComposingText(text: String) {
      var wordStart = cursor
      while (wordStart > 0 && (buffer[wordStart - 1].isLetter() || buffer[wordStart - 1] == '\'')) {
        wordStart--
      }
      buffer.replace(wordStart, cursor, text)
      cursor = wordStart + text.length
    }

    override fun finishComposingText() = Unit

    override fun deleteBeforeCursor(count: Int) {
      val start = (cursor - count).coerceAtLeast(0)
      buffer.delete(start, cursor)
      cursor = start
    }

    override fun moveCursor(delta: Int) {
      cursor = (cursor + delta).coerceIn(0, buffer.length)
    }

    override fun performPrimaryAction() {
      actionPerformed = true
    }

    override fun dismissKeyboard() = Unit
    override fun openCompanionSettings() {
      settingsOpened++
    }
    override fun startOrStopVoiceInput() {
      voiceInvocations++
    }
  }

  @Test
  fun `layout matches exact 5-row specification with SYM, Mic, and Settings on bottom row`() {
    val rows = TvKeyboardLayout.rows
    assertEquals(5, rows.size)
    assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), rows[0].map { it.primaryLabel })
    assertEquals(listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")"), rows[0].map { it.secondaryHint })
    assertEquals(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), rows[1].map { it.primaryLabel })
    assertEquals(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "/"), rows[2].map { it.primaryLabel })
    assertEquals(
      listOf("⇧", "z", "x", "c", "v", "b", "n", "m", ".", "⌫"),
      rows[3].map { it.primaryLabel },
    )

    // Verify '/' has no popup options and '.' has '.com'
    val slashAction = rows[2][9].action as KeyAction.Character
    val dotAction = rows[3][8].action as KeyAction.Character
    assertTrue(slashAction.popupAlternates.isEmpty())
    assertNull(rows[2][9].secondaryHint)
    assertEquals(listOf(".com"), dotAction.popupAlternates)
    assertEquals(".com", rows[3][8].secondaryHint)

    // Row 4: SYM, Mic, Settings, Cursor Left, Space, Cursor Right, Primary Action
    assertEquals(7, rows[4].size)
    assertTrue(rows[4][0].action is KeyAction.SymbolPicker)
    assertEquals(KeyAction.VoiceInput, rows[4][1].action)
    assertEquals(KeyAction.OpenSettings, rows[4][2].action)
    assertEquals(KeyAction.CursorLeft, rows[4][3].action)
    assertEquals(KeyAction.Space, rows[4][4].action)
    assertEquals(KeyAction.CursorRight, rows[4][5].action)
    assertEquals(KeyAction.PrimaryAction, rows[4][6].action)
  }

  @Test
  fun `holding number key keeps focus on key until dpad UP selects shifted symbol`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Press and hold '2' (row 0, col 1 -> '@')
    controller.focusKeyAt(0, 1)
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()

    val popup = controller.uiState.value.miniPopup
    assertNotNull(popup)
    assertEquals(listOf("@"), popup!!.options)
    assertEquals(-1, popup.selectedIndex)

    // Release from hold keeps popup visible with focus still on held key
    controller.onFocusedPressUp()
    assertEquals(-1, controller.uiState.value.miniPopup?.selectedIndex)

    // Press D-pad UP -> moves focus up into the '@' popup option (never cancels on UP)
    controller.moveFocusUp()
    assertEquals(0, controller.uiState.value.miniPopup?.selectedIndex)
    controller.moveFocusUp()
    assertEquals(0, controller.uiState.value.miniPopup?.selectedIndex)

    // Center tap commits '@'
    controller.onFocusedPressDown()
    controller.onFocusedPressUp()
    assertNull(controller.uiState.value.miniPopup)
    assertEquals("@", target.buffer.toString())
  }

  @Test
  fun `symbol button opens 20-symbol popup and supports multi-row dpad navigation`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Tap SYM key at row 4, col 0
    controller.focusKeyAt(4, 0)
    controller.onKeyPressDown(4, 0)
    controller.onKeyPressUp(4, 0)

    val popup = controller.uiState.value.miniPopup
    assertNotNull(popup)
    assertEquals(
      listOf(",", "?", "-", "_", "=", "+", ":", ";", "\"", "'", "`", "~", "<", ">", "[", "]", "{", "}", "|", "\\"),
      popup!!.options,
    )
    assertEquals(10, popup.columns)
    assertEquals(0, popup.selectedIndex) // ','

    // Move Down -> row 1 col 0 (index 10 = '`')
    controller.moveFocusDown()
    assertEquals(10, controller.uiState.value.miniPopup?.selectedIndex)

    // Move Right twice -> index 12 ('<')
    controller.moveFocusRight()
    controller.moveFocusRight()
    assertEquals(12, controller.uiState.value.miniPopup?.selectedIndex)

    // Confirm with Center tap
    controller.onFocusedPressDown()
    controller.onFocusedPressUp()
    assertNull(controller.uiState.value.miniPopup)
    assertEquals("<", target.buffer.toString())
  }

  @Test
  fun `cursor left and right keys navigate inside typed text`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Type "ac"
    controller.onKeyPressDown(2, 0); controller.onKeyPressUp(2, 0) // a
    controller.onKeyPressDown(3, 3); controller.onKeyPressUp(3, 3) // c
    assertEquals("ac", target.buffer.toString())
    assertEquals(2, target.cursor)

    // Cursor left once (row 4, col 3) -> between 'a' and 'c'
    controller.onKeyPressDown(4, 3); controller.onKeyPressUp(4, 3)
    assertEquals(1, target.cursor)

    // Type 'b' -> "abc"
    controller.onKeyPressDown(3, 5); controller.onKeyPressUp(3, 5)
    assertEquals("abc", target.buffer.toString())
    assertEquals(2, target.cursor)

    // Cursor right (row 4, col 5) -> end
    controller.onKeyPressDown(4, 5); controller.onKeyPressUp(4, 5)
    assertEquals(3, target.cursor)
  }

  @Test
  fun `suggestions remain empty until typing starts and clear after selecting a word`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope, dictionary = OfflineTrieDictionary())
    controller.settings = KeyboardSettings(showSuggestions = true)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Nothing up top before typing starts
    assertTrue(controller.uiState.value.suggestions.isEmpty())

    // Type "net" -> n is (3,6), e is (1,2), t is (1,4)
    controller.onKeyPressDown(3, 6); controller.onKeyPressUp(3, 6) // n
    controller.onKeyPressDown(1, 2); controller.onKeyPressUp(1, 2) // e
    controller.onKeyPressDown(1, 4); controller.onKeyPressUp(1, 4) // t

    val suggestions = controller.uiState.value.suggestions
    assertTrue(suggestions.contains("netflix"))
    val idx = suggestions.indexOf("netflix")
    controller.onSuggestionClicked(idx)
    assertEquals("netflix ", target.buffer.toString())
    assertTrue(controller.uiState.value.suggestions.isEmpty())
  }

  @Test
  fun `case toggle cycles shift and caps lock properly`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Shift ON -> next char uppercase then auto-reset
    controller.onKeyPressDown(3, 0); controller.onKeyPressUp(3, 0)
    assertEquals(ShiftState.SHIFT, controller.uiState.value.shiftState)
    controller.onKeyPressDown(1, 0); controller.onKeyPressUp(1, 0) // Q
    assertEquals("Q", target.buffer.toString())
    assertEquals(ShiftState.OFF, controller.uiState.value.shiftState)

    // Press Shift twice -> CAPS_LOCK stays active
    controller.onKeyPressDown(3, 0); controller.onKeyPressUp(3, 0)
    controller.onKeyPressDown(3, 0); controller.onKeyPressUp(3, 0)
    assertEquals(ShiftState.CAPS_LOCK, controller.uiState.value.shiftState)
    controller.onKeyPressDown(2, 0); controller.onKeyPressUp(2, 0) // A
    controller.onKeyPressDown(2, 1); controller.onKeyPressUp(2, 1) // S
    assertEquals("QAS", target.buffer.toString())
    assertEquals(ShiftState.CAPS_LOCK, controller.uiState.value.shiftState)
  }

  @Test
  fun `holding backspace deletes word by word cleanly without duplicating text`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    target.commitText("hello world bring")
    controller.attachTarget(target)

    // Focus and hold Backspace (row 3, col 9)
    controller.focusKeyAt(3, 9)
    controller.onFocusedPressDown()

    // After 350ms -> deletes "bring" without creating "bringbrin"
    advanceTimeBy(350)
    runCurrent()
    assertEquals("hello world ", target.buffer.toString())

    // After another 150ms -> deletes "world " leaving "hello "
    advanceTimeBy(150)
    runCurrent()
    assertEquals("hello ", target.buffer.toString())

    // After another 150ms -> deletes "hello " -> completely cleared
    advanceTimeBy(150)
    runCurrent()
    assertEquals("", target.buffer.toString())

    controller.onFocusedPressUp()
    assertEquals("", target.buffer.toString())
  }

  @Test
  fun `dpad down from letter v lands directly on spacebar`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // 'v' is at row 3, col 4; Spacebar is at row 4, col 4
    controller.focusKeyAt(3, 4)
    controller.moveFocusDown()
    assertEquals(4, controller.uiState.value.focusedRow)
    assertEquals(4, controller.uiState.value.focusedCol)
    assertEquals(KeyAction.Space, TvKeyboardLayout.rows[4][controller.uiState.value.focusedCol].action)
  }

  @Test
  fun `bottom row voice and settings keys work and keyboard wraps horizontally without wrapping vertically`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope, dictionary = OfflineTrieDictionary())
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Voice key at row 4, col 1
    controller.onKeyPressDown(4, 1); controller.onKeyPressUp(4, 1)
    assertEquals(1, target.voiceInvocations)
    controller.commitVoiceResult("hello world")
    assertEquals("hello world", target.buffer.toString())

    // Settings key at row 4, col 2
    controller.onKeyPressDown(4, 2); controller.onKeyPressUp(4, 2)
    assertEquals(1, target.settingsOpened)

    // Disable suggestions -> Move Up from row 0 stays put on row 0 (no vertical wrap)
    controller.settings = KeyboardSettings(showSuggestions = false)
    controller.focusKeyAt(0, 3)
    controller.moveFocusUp()
    assertEquals(FocusZone.KEYS, controller.uiState.value.focusZone)
    assertEquals(0, controller.uiState.value.focusedRow)
    assertEquals(3, controller.uiState.value.focusedCol)

    // Move Down from bottom row 4 stays put on row 4 (no vertical wrap)
    controller.focusKeyAt(4, 4)
    controller.moveFocusDown()
    assertEquals(FocusZone.KEYS, controller.uiState.value.focusZone)
    assertEquals(4, controller.uiState.value.focusedRow)
    assertEquals(4, controller.uiState.value.focusedCol)

    // Horizontal wrap-around remains enabled
    controller.focusKeyAt(1, 0)
    controller.moveFocusLeft()
    assertEquals(1, controller.uiState.value.focusedRow)
    assertEquals(9, controller.uiState.value.focusedCol)
    controller.moveFocusRight()
    assertEquals(1, controller.uiState.value.focusedRow)
    assertEquals(0, controller.uiState.value.focusedCol)

    // With suggestions active, Up into suggestions stays on suggestions (no wrap to bottom)
    controller.settings = KeyboardSettings(showSuggestions = true)
    controller.onKeyPressDown(4, 4); controller.onKeyPressUp(4, 4) // space
    controller.onKeyPressDown(3, 6); controller.onKeyPressUp(3, 6) // n
    controller.onKeyPressDown(1, 2); controller.onKeyPressUp(1, 2) // e
    assertTrue(controller.uiState.value.suggestions.isNotEmpty())
    controller.focusKeyAt(0, 0)
    controller.moveFocusUp()
    assertEquals(FocusZone.SUGGESTIONS, controller.uiState.value.focusZone)
    controller.moveFocusUp()
    assertEquals(FocusZone.SUGGESTIONS, controller.uiState.value.focusZone)
  }

  @Test
  fun `default settings use crisp white key text color with 8 bright color choices`() {
    val defaults = KeyboardSettings()
    assertEquals(KeyTextColor.CRISP_WHITE, defaults.keyTextColor)
    assertEquals(8, KeyTextColor.entries.size)
    // Verify every option has high luminance over dark backgrounds (no dark colors)
    KeyTextColor.entries.forEach { option ->
      val r = option.color.red
      val g = option.color.green
      val b = option.color.blue
      val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
      assertTrue("Expected bright color for ${option.label}, luminance=$luminance", luminance > 0.35f)
    }
  }

  @Test
  fun `keyboard size presets scale horizontally and scale key content proportionally`() {
    assertEquals(0.60f, KeyDensity.COMPACT.widthFraction, 0.001f)
    assertEquals(0.80f, KeyDensity.STANDARD.widthFraction, 0.001f)
    assertEquals(1.00f, KeyDensity.LARGE.widthFraction, 0.001f)

    assertTrue(KeyDensity.COMPACT.contentScale < KeyDensity.STANDARD.contentScale)
    assertEquals(1.0f, KeyDensity.STANDARD.contentScale, 0.001f)
    assertTrue(KeyDensity.LARGE.contentScale > KeyDensity.STANDARD.contentScale)
  }

  @Test
  fun `overlay opacity presets provide 65, 80, and 95 percent transparency levels with 95 and standard and suggestions off as default`() {
    val defaults = KeyboardSettings()
    assertEquals(OverlayOpacity.SOLID, defaults.overlayOpacity)
    assertEquals(KeyDensity.STANDARD, defaults.keyDensity)
    assertEquals(false, defaults.showSuggestions)

    assertEquals("Glass (65%)", OverlayOpacity.TRANSLUCENT.label)
    assertEquals(0.65f, OverlayOpacity.TRANSLUCENT.alpha, 0.001f)
    assertEquals("Obsidian (80%)", OverlayOpacity.BALANCED.label)
    assertEquals(0.80f, OverlayOpacity.BALANCED.alpha, 0.001f)
    assertEquals("Deep Solid (95%)", OverlayOpacity.SOLID.label)
    assertEquals(0.95f, OverlayOpacity.SOLID.alpha, 0.001f)
  }

  @Test
  fun `holding period opens dot com popup, UP selects dot com, DOWN returns to period, and left right or back cancels`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    var dismissedKeyboard = false
    val fakeTarget = FakeTextTarget()
    val target = object : TextInputTarget by fakeTarget {
      override fun dismissKeyboard() {
        dismissedKeyboard = true
      }
    }
    controller.attachTarget(target)

    // Hold '.' at (3, 8) -> opens '.com' popup with focus on '.' (-1)
    controller.focusKeyAt(3, 8)
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()
    assertEquals(listOf(".com"), controller.uiState.value.miniPopup?.options)
    assertEquals(-1, controller.uiState.value.miniPopup?.selectedIndex)
    controller.onFocusedPressUp()

    // Pressing UP selects '.com' (0), pressing DOWN moves back to '.' (-1), pressing DOWN again cancels
    controller.moveFocusUp()
    assertEquals(0, controller.uiState.value.miniPopup?.selectedIndex)
    controller.moveFocusDown()
    assertEquals(-1, controller.uiState.value.miniPopup?.selectedIndex)
    controller.moveFocusDown()
    assertNull(controller.uiState.value.miniPopup)

    // Re-open on '.', press UP -> select '.com' -> Center commits ".com"
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()
    controller.onFocusedPressUp()
    controller.moveFocusUp()
    controller.onFocusedPressDown()
    controller.onFocusedPressUp()
    assertNull(controller.uiState.value.miniPopup)
    assertEquals(".com", fakeTarget.buffer.toString())

    // Re-open on '.', pressing Left cancels cleanly
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()
    controller.onFocusedPressUp()
    assertNotNull(controller.uiState.value.miniPopup)
    controller.moveFocusLeft()
    assertNull(controller.uiState.value.miniPopup)

    // Re-open on '.' and cancel with Right
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()
    controller.onFocusedPressUp()
    assertNotNull(controller.uiState.value.miniPopup)
    controller.moveFocusRight()
    assertNull(controller.uiState.value.miniPopup)

    // Re-open on '.' and press Back -> closes popup ONLY, not keyboard
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()
    controller.onFocusedPressUp()
    assertNotNull(controller.uiState.value.miniPopup)
    controller.handleBackPressed()
    assertNull(controller.uiState.value.miniPopup)
    assertEquals(false, dismissedKeyboard)

    // Press Back again with no popup -> dismisses keyboard normally
    controller.handleBackPressed()
    assertEquals(true, dismissedKeyboard)
  }

  @Test
  fun `holding any letter opens capitalized popup and commits uppercase letter on up then center`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Verify every letter key defines its capitalized alternate popup and top-right preview hint
    val letterKeys = TvKeyboardLayout.rows.flatten().filter {
      it.id.startsWith("key_") && it.primaryLabel.length == 1 && it.primaryLabel[0].isLetter()
    }
    assertEquals(26, letterKeys.size)
    letterKeys.forEach { key ->
      val action = key.action as KeyAction.Character
      assertEquals(key.primaryLabel.uppercase(), key.secondaryHint)
      assertEquals(listOf(key.primaryLabel.uppercase()), action.popupAlternates)
    }

    // Hold 'q' (row 1, col 0) -> opens ['Q'] popup with focus on 'q' (-1)
    controller.focusKeyAt(1, 0)
    controller.onFocusedPressDown()
    advanceTimeBy(400)
    runCurrent()

    val popup = controller.uiState.value.miniPopup
    assertNotNull(popup)
    assertEquals(listOf("Q"), popup!!.options)
    assertEquals(-1, popup.selectedIndex)

    // Release hold, press UP to select 'Q', press Center to commit "Q"
    controller.onFocusedPressUp()
    controller.moveFocusUp()
    assertEquals(0, controller.uiState.value.miniPopup?.selectedIndex)
    controller.onFocusedPressDown()
    controller.onFocusedPressUp()

    assertNull(controller.uiState.value.miniPopup)
    assertEquals("Q", target.buffer.toString())
  }
}
