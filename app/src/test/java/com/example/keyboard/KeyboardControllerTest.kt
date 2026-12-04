package com.example.keyboard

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

    override fun getTextBeforeCursor(length: Int): String {
      val start = (cursor - length).coerceAtLeast(0)
      return buffer.substring(start, cursor)
    }

    override fun commitText(text: String) {
      buffer.insert(cursor, text)
      cursor += text.length
    }

    override fun setComposingText(text: String) {
      // For unit test simplicity, replace trailing word chars before cursor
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
    override fun switchSystemKeyboard() = Unit
    override fun openCompanionSettings() = Unit
    override fun playKeyClickSound() = Unit
  }

  @Test
  fun `layout matches exact 5-row Gboard-style TV specification`() {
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
    assertEquals(4, rows[4].size)
    assertEquals(KeyAction.CursorLeft, rows[4][0].action)
    assertEquals(KeyAction.Space, rows[4][1].action)
    assertEquals(KeyAction.CursorRight, rows[4][2].action)
    assertEquals(KeyAction.PrimaryAction, rows[4][3].action)
  }

  @Test
  fun `holding number key opens mini popup and commits shifted symbol`() = runTest {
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
    assertEquals(listOf("@", "2"), popup!!.options)
    assertEquals(0, popup.selectedIndex)

    // Release from hold keeps popup visible; next Center tap commits '@'
    controller.onFocusedPressUp()
    assertNotNull(controller.uiState.value.miniPopup)

    controller.onFocusedPressDown()
    controller.onFocusedPressUp()
    assertNull(controller.uiState.value.miniPopup)
    assertEquals("@", target.buffer.toString())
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

    // Cursor left once -> between 'a' and 'c'
    controller.onKeyPressDown(4, 0); controller.onKeyPressUp(4, 0)
    assertEquals(1, target.cursor)

    // Type 'b' -> "abc"
    controller.onKeyPressDown(3, 5); controller.onKeyPressUp(3, 5)
    assertEquals("abc", target.buffer.toString())
    assertEquals(2, target.cursor)

    // Cursor right -> end
    controller.onKeyPressDown(4, 2); controller.onKeyPressUp(4, 2)
    assertEquals(3, target.cursor)
  }

  @Test
  fun `word suggestions update and apply cleanly`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    // Type "net" -> n is (3,6), e is (1,2), t is (1,4)
    controller.onKeyPressDown(3, 6); controller.onKeyPressUp(3, 6) // n
    controller.onKeyPressDown(1, 2); controller.onKeyPressUp(1, 2) // e
    controller.onKeyPressDown(1, 4); controller.onKeyPressUp(1, 4) // t

    val suggestions = controller.uiState.value.suggestions
    assertTrue(suggestions.contains("netflix"))
    val idx = suggestions.indexOf("netflix")
    controller.onSuggestionClicked(idx)
    assertEquals("netflix ", target.buffer.toString())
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
  fun `dpad movement wraps horizontally and navigates between rows and suggestions`() = runTest {
    val scope = TestScope(StandardTestDispatcher(testScheduler))
    val controller = KeyboardController(scope)
    val target = FakeTextTarget()
    controller.attachTarget(target)

    controller.focusKeyAt(1, 0) // 'q'
    controller.moveFocusLeft()
    assertEquals(9, controller.uiState.value.focusedCol) // wraps to 'p'

    controller.moveFocusUp() // Row 0 ('0')
    assertEquals(0, controller.uiState.value.focusedRow)
    assertEquals(9, controller.uiState.value.focusedCol)

    controller.moveFocusUp() // Top Suggestion/Utility bar
    assertEquals(FocusZone.SUGGESTIONS, controller.uiState.value.focusZone)

    controller.moveFocusDown() // Back to Row 0
    assertEquals(FocusZone.KEYS, controller.uiState.value.focusZone)
    assertEquals(0, controller.uiState.value.focusedRow)
  }
}
