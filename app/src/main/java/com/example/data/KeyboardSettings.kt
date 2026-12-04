package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.PureWhiteFocus

enum class FocusAccent(val label: String, val color: Color, val focusedBg: Color) {
  CYAN("Electric Cyan", CyanElectric, Color(0xFF16354D)),
  AMBER("Amber Gold", AmberGold, Color(0xFF42300D)),
  EMERALD("Emerald Mint", EmeraldMint, Color(0xFF11392B)),
  WHITE("Pure White", PureWhiteFocus, Color(0xFF2B3547)),
}

enum class OverlayOpacity(val label: String, val alpha: Float) {
  TRANSLUCENT("Glass (78%)", 0.78f),
  BALANCED("Obsidian (88%)", 0.88f),
  SOLID("Deep Solid (96%)", 0.96f),
}

enum class KeyDensity(val label: String, val keyHeightDp: Int) {
  COMPACT("Compact", 38),
  STANDARD("Standard", 43),
  LARGE("10-Foot Large", 50),
}

data class KeyboardSettings(
  val focusAccent: FocusAccent = FocusAccent.CYAN,
  val overlayOpacity: OverlayOpacity = OverlayOpacity.TRANSLUCENT,
  val keyDensity: KeyDensity = KeyDensity.STANDARD,
  val showSuggestions: Boolean = true,
  val enableQuickShortcuts: Boolean = true,
  val showShortcutLegend: Boolean = true,
  val keyClickSound: Boolean = true,
  val githubRepo: String = "",
)
