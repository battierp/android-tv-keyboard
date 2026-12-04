package com.example.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FocusAccent
import com.example.data.KeyDensity
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.keyboard.KeyboardController
import com.example.keyboard.KeyboardOverlayUi
import com.example.keyboard.KeyboardUiState
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: KeyboardSettings,
  previewUiState: KeyboardUiState,
  previewController: KeyboardController,
  onFocusAccentSelected: (FocusAccent) -> Unit,
  onOverlayOpacitySelected: (OverlayOpacity) -> Unit,
  onKeyDensitySelected: (KeyDensity) -> Unit,
  onShowSuggestionsChanged: (Boolean) -> Unit,
  onEnableQuickShortcutsChanged: (Boolean) -> Unit,
  onShowShortcutLegendChanged: (Boolean) -> Unit,
  onKeyClickSoundChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val accentColor = settings.focusAccent.color

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(ObsidianDeep, Color(0xFF0E1522), ObsidianDeep)
        )
      ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 1040.dp)
        .align(Alignment.TopCenter)
        .verticalScroll(scrollState)
        .padding(horizontal = 24.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.displaySmall,
        color = TextPrimary,
      )

      // Live Overlay Preview
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianCardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.settings_live_preview),
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
          )
          KeyboardOverlayUi(
            uiState = previewUiState,
            settings = settings,
            controller = previewController,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)),
          )
        }
      }

      // Focus Accent Selector
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianCardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = stringResource(R.string.settings_focus_accent),
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FocusAccent.entries.forEach { accent ->
                val selected = settings.focusAccent == accent
                OptionChip(
                  label = accent.label,
                  selected = selected,
                  accentColor = accent.color,
                  swatchColor = accent.color,
                  onClick = { onFocusAccentSelected(accent) },
                  testTag = "accent_option_${accent.name.lowercase()}",
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = stringResource(R.string.settings_overlay_opacity),
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OverlayOpacity.entries.forEach { opacity ->
                OptionChip(
                  label = opacity.label,
                  selected = settings.overlayOpacity == opacity,
                  accentColor = accentColor,
                  onClick = { onOverlayOpacitySelected(opacity) },
                  testTag = "opacity_option_${opacity.name.lowercase()}",
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = stringResource(R.string.settings_key_density),
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KeyDensity.entries.forEach { density ->
                OptionChip(
                  label = density.label,
                  selected = settings.keyDensity == density,
                  accentColor = accentColor,
                  onClick = { onKeyDensitySelected(density) },
                  testTag = "density_option_${density.name.lowercase()}",
                )
              }
            }
          }
        }
      }

      // Behavior & Shortcuts Toggles
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianCardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SettingToggleRow(
            title = stringResource(R.string.settings_suggestions_title),
            description = stringResource(R.string.settings_suggestions_desc),
            checked = settings.showSuggestions,
            accentColor = accentColor,
            onCheckedChange = onShowSuggestionsChanged,
            testTag = "toggle_suggestions",
          )
          SettingToggleRow(
            title = stringResource(R.string.settings_shortcuts_title),
            description = stringResource(R.string.settings_shortcuts_desc),
            checked = settings.enableQuickShortcuts,
            accentColor = accentColor,
            onCheckedChange = onEnableQuickShortcutsChanged,
            testTag = "toggle_quick_shortcuts",
          )
          SettingToggleRow(
            title = stringResource(R.string.settings_legend_title),
            description = stringResource(R.string.settings_legend_desc),
            checked = settings.showShortcutLegend,
            accentColor = accentColor,
            onCheckedChange = onShowShortcutLegendChanged,
            testTag = "toggle_shortcut_legend",
          )
          SettingToggleRow(
            title = stringResource(R.string.settings_sound_title),
            description = stringResource(R.string.settings_sound_desc),
            checked = settings.keyClickSound,
            accentColor = accentColor,
            onCheckedChange = onKeyClickSoundChanged,
            testTag = "toggle_key_sound",
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun OptionChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  testTag: String,
  swatchColor: Color? = null,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) accentColor.copy(alpha = 0.18f) else ObsidianElevated,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) accentColor else ObsidianCardBorder,
    ),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (swatchColor != null) {
        Box(
          modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(swatchColor)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
        )
      }
      Text(
        text = label,
        color = if (selected) TextPrimary else TextSecondary,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      )
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  accentColor: Color,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ObsidianElevated,
    border = BorderStroke(1.dp, ObsidianCardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable { onCheckedChange(!checked) }
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(checkedTrackColor = accentColor),
      )
    }
  }
}
