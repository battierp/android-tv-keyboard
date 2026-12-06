package com.example.keyboard

enum class ShiftState {
  OFF,
  SHIFT,
  CAPS_LOCK,
}

enum class FocusZone {
  SUGGESTIONS,
  KEYS,
}

enum class ImeActionLabel(val label: String) {
  SEARCH("Search"),
  GO("Go"),
  NEXT("Next"),
  SEND("Send"),
  DONE("Done"),
  ENTER("Enter"),
}

sealed interface KeyAction {
  data class Character(
    val lower: String,
    val upper: String = lower.uppercase(),
    val popupAlternates: List<String> = emptyList(),
  ) : KeyAction

  data object CaseToggle : KeyAction
  data object Backspace : KeyAction
  data class SymbolPicker(
    val options: List<String>,
    val columns: Int = 10,
  ) : KeyAction
  data object VoiceInput : KeyAction
  data object OpenSettings : KeyAction
  data object CursorLeft : KeyAction
  data object Space : KeyAction
  data object CursorRight : KeyAction
  data object PrimaryAction : KeyAction
}

data class KeySpec(
  val id: String,
  val primaryLabel: String,
  val secondaryHint: String? = null,
  val weight: Float = 1f,
  val isSpecial: Boolean = false,
  val action: KeyAction,
)

data class MiniPopupState(
  val anchorRow: Int,
  val anchorCol: Int,
  val options: List<String>,
  val columns: Int = options.size.coerceAtLeast(1),
  val selectedIndex: Int = 0,
  val canFocusAnchor: Boolean = false,
)

data class KeyboardUiState(
  val shiftState: ShiftState = ShiftState.OFF,
  val focusZone: FocusZone = FocusZone.KEYS,
  val focusedRow: Int = 1,
  val focusedCol: Int = 0,
  val focusedSuggestionIndex: Int = 0,
  val composingWord: String = "",
  val suggestions: List<String> = emptyList(),
  val imeActionLabel: ImeActionLabel = ImeActionLabel.SEARCH,
  val miniPopup: MiniPopupState? = null,
  val activePressedKeyId: String? = null,
  val shortcutBannerMessage: String? = null,
  val isVoiceListening: Boolean = false,
)

object TvKeyboardLayout {
  val EXTRA_SYMBOLS: List<String> = listOf(
    ",", "?", "-", "_", "=", "+", ":", ";", "\"", "'",
    "`", "~", "<", ">", "[", "]", "{", "}", "|", "\\",
  )

  val rows: List<List<KeySpec>> = listOf(
    // Row 0: 1 2 3 4 5 6 7 8 9 0 (hold for ! @ # $ % ^ & * ( ))
    listOf(
      numberKey("1", "!"),
      numberKey("2", "@"),
      numberKey("3", "#"),
      numberKey("4", "$"),
      numberKey("5", "%"),
      numberKey("6", "^"),
      numberKey("7", "&"),
      numberKey("8", "*"),
      numberKey("9", "("),
      numberKey("0", ")"),
    ),
    // Row 1: q w e r t y u i o p
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { letterKey(it) },
    // Row 2: a s d f g h j k l /
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { letterKey(it) } + listOf(
      KeySpec(
        id = "key_slash",
        primaryLabel = "/",
        action = KeyAction.Character(
          lower = "/",
          upper = "/",
        ),
      )
    ),
    // Row 3: Case Toggle, z x c v b n m, ., Backspace
    listOf(
      KeySpec(
        id = "key_shift",
        primaryLabel = "⇧",
        isSpecial = true,
        action = KeyAction.CaseToggle,
      )
    ) + listOf("z", "x", "c", "v", "b", "n", "m").map { letterKey(it) } + listOf(
      KeySpec(
        id = "key_dot",
        primaryLabel = ".",
        secondaryHint = ".com",
        action = KeyAction.Character(
          lower = ".",
          upper = ".",
          popupAlternates = listOf(".com"),
        ),
      ),
      KeySpec(
        id = "key_backspace",
        primaryLabel = "⌫",
        isSpecial = true,
        action = KeyAction.Backspace,
      ),
    ),
    // Row 4: Symbols, Voice Mic, Settings, Cursor Left, Space Bar, Cursor Right, Search / Enter
    listOf(
      KeySpec(
        id = "key_symbols",
        primaryLabel = "SYM",
        weight = 1.0f,
        isSpecial = true,
        action = KeyAction.SymbolPicker(options = EXTRA_SYMBOLS, columns = 10),
      ),
      KeySpec(
        id = "key_voice",
        primaryLabel = "Mic",
        weight = 1.0f,
        isSpecial = true,
        action = KeyAction.VoiceInput,
      ),
      KeySpec(
        id = "key_settings",
        primaryLabel = "Settings",
        weight = 1.0f,
        isSpecial = true,
        action = KeyAction.OpenSettings,
      ),
      KeySpec(
        id = "key_cursor_left",
        primaryLabel = "◀",
        weight = 1.0f,
        isSpecial = true,
        action = KeyAction.CursorLeft,
      ),
      KeySpec(
        id = "key_space",
        primaryLabel = "Space",
        weight = 3.2f,
        isSpecial = false,
        action = KeyAction.Space,
      ),
      KeySpec(
        id = "key_cursor_right",
        primaryLabel = "▶",
        weight = 1.0f,
        isSpecial = true,
        action = KeyAction.CursorRight,
      ),
      KeySpec(
        id = "key_action",
        primaryLabel = "Search",
        weight = 1.8f,
        isSpecial = true,
        action = KeyAction.PrimaryAction,
      ),
    ),
  )

  private fun numberKey(digit: String, symbol: String): KeySpec = KeySpec(
    id = "key_$digit",
    primaryLabel = digit,
    secondaryHint = symbol,
    action = KeyAction.Character(
      lower = digit,
      upper = digit,
      popupAlternates = listOf(symbol),
    ),
  )

  private fun letterKey(ch: String): KeySpec = KeySpec(
    id = "key_$ch",
    primaryLabel = ch,
    secondaryHint = ch.uppercase(),
    action = KeyAction.Character(
      lower = ch,
      upper = ch.uppercase(),
      popupAlternates = listOf(ch.uppercase()),
    ),
  )
}
