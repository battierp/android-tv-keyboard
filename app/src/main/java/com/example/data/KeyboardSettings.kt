package com.example.data

import androidx.compose.ui.graphics.Color

enum class KeyTextColor(val label: String, val color: Color) {
  CRISP_WHITE("Crisp White", Color(0xFFF8FAFC)),
  ELECTRIC_CYAN("Electric Cyan", Color(0xFF38BDF8)),
  BRIGHT_GOLD("Bright Gold", Color(0xFFFFD600)),
  MINT_EMERALD("Mint Emerald", Color(0xFF34D399)),
  CORAL_PEACH("Coral Peach", Color(0xFFFF8A65)),
  SKY_LAVENDER("Sky Lavender", Color(0xFFC4B5FD)),
  HOT_PINK("Hot Pink", Color(0xFFF472B6)),
  LIME_GLOW("Lime Glow", Color(0xFFA3E635)),
}

enum class OverlayOpacity(val label: String, val alpha: Float) {
  TRANSLUCENT("Glass (78%)", 0.78f),
  BALANCED("Obsidian (88%)", 0.88f),
  SOLID("Deep Solid (96%)", 0.96f),
}

enum class KeyDensity(
  val label: String,
  val keyHeightDp: Int,
  val widthFraction: Float,
  val contentScale: Float,
) {
  COMPACT("Compact", 38, 0.60f, 38f / 43f),
  STANDARD("Standard", 43, 0.80f, 1.0f),
  LARGE("Large", 50, 1.0f, 50f / 43f),
}

data class KeyboardSettings(
  val keyTextColor: KeyTextColor = KeyTextColor.CRISP_WHITE,
  val overlayOpacity: OverlayOpacity = OverlayOpacity.TRANSLUCENT,
  val keyDensity: KeyDensity = KeyDensity.STANDARD,
  val showSuggestions: Boolean = true,
)
