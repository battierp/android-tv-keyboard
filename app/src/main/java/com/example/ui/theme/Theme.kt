package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LuminaDarkColorScheme = darkColorScheme(
  primary = CyanElectric,
  onPrimary = ObsidianDeep,
  primaryContainer = KeyFocusedSurface,
  onPrimaryContainer = TextPrimary,
  secondary = CyanSoft,
  onSecondary = ObsidianDeep,
  tertiary = AmberGold,
  background = ObsidianDeep,
  onBackground = TextPrimary,
  surface = ObsidianSurface,
  onSurface = TextPrimary,
  surfaceVariant = ObsidianElevated,
  onSurfaceVariant = TextSecondary,
  outline = ObsidianCardBorder,
)

@Composable
fun LuminaKeysTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = LuminaDarkColorScheme,
    typography = LuminaTypography,
    content = content,
  )
}
