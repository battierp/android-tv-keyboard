package com.example.ui.companion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.KeyDensity
import com.example.data.KeyTextColor
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.data.UpdateCheckResult
import com.example.data.UpdateInstallState
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BrightGoldSurface
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun UnifiedSettingsScreen(
  statusState: CompanionStatusUiState,
  settings: KeyboardSettings,
  onEnableKeyboardClick: () -> Unit,
  onSelectKeyboardClick: () -> Unit,
  onRefreshStatusClick: () -> Unit,
  onSystemTestTextChange: (String) -> Unit,
  onClearTestText: () -> Unit,
  onKeyTextColorSelected: (KeyTextColor) -> Unit,
  onOverlayOpacitySelected: (OverlayOpacity) -> Unit,
  onKeyDensitySelected: (KeyDensity) -> Unit,
  onShowSuggestionsChanged: (Boolean) -> Unit,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallClick: (String, String) -> Unit,
  onGrantInstallPermissionClick: () -> Unit,
  onRetryInstallClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val accentColor = CyanElectric
  val isFullyActivated = statusState.isImeEnabled && statusState.isImeDefault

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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.displaySmall,
              color = TextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.hero_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
          )
        }

        StatusBadgePill(
          isEnabled = statusState.isImeEnabled,
          isDefault = statusState.isImeDefault,
          accentColor = accentColor,
        )
      }

      if (statusState.hasHardwareKeyboard) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = StatusWarning.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = StatusWarning,
            )
            Text(
              text = stringResource(R.string.hardware_keyboard_warning),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
        }
      }

      // Google TV Activation Wizard Card (automatically hidden once enabled AND active default)
      AnimatedVisibility(visible = !isFullyActivated) {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
          border = BorderStroke(1.dp, ObsidianCardBorder),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("google_tv_activation_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.setup_card_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              GoldFocusableWrapper(shape = RoundedCornerShape(20.dp)) { focusModifier ->
                OutlinedButton(
                  onClick = onRefreshStatusClick,
                  modifier = focusModifier
                    .focusProperties {
                      left = FocusRequester.Cancel
                      right = FocusRequester.Cancel
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_ime_status_button"),
                  border = BorderStroke(1.dp, ObsidianCardBorder),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = stringResource(R.string.btn_refresh_status))
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              SetupStepItem(
                title = stringResource(R.string.setup_step_one_title),
                description = stringResource(R.string.setup_step_one_desc),
                completed = statusState.isImeEnabled,
                statusText = if (statusState.isImeEnabled) {
                  stringResource(R.string.status_enabled)
                } else {
                  stringResource(R.string.status_not_enabled)
                },
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
              )
              SetupStepItem(
                title = stringResource(R.string.setup_step_two_title),
                description = stringResource(R.string.setup_step_two_desc),
                completed = statusState.isImeDefault,
                statusText = if (statusState.isImeDefault) {
                  stringResource(R.string.status_active)
                } else {
                  stringResource(R.string.status_inactive)
                },
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
              )
            }

            if (statusState.settingsFallbackNotice) {
              Text(
                text = stringResource(R.string.oem_settings_fallback_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusWarning,
              )
            }

            val manageKeyboardsRequester = remember { FocusRequester() }
            val chooseKeyboardRequester = remember { FocusRequester() }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              GoldFocusableWrapper(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
              ) { focusModifier ->
                Button(
                  onClick = onEnableKeyboardClick,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = ObsidianDeep,
                  ),
                  modifier = focusModifier
                    .focusRequester(manageKeyboardsRequester)
                    .focusProperties {
                      left = FocusRequester.Cancel
                      right = if (statusState.isImeEnabled) chooseKeyboardRequester else FocusRequester.Cancel
                    }
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("manage_keyboards_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.btn_open_keyboard_settings),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }

              GoldFocusableWrapper(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
              ) { focusModifier ->
                FilledTonalButton(
                  onClick = onSelectKeyboardClick,
                  enabled = statusState.isImeEnabled,
                  modifier = focusModifier
                    .focusRequester(chooseKeyboardRequester)
                    .focusProperties {
                      left = manageKeyboardsRequester
                      right = FocusRequester.Cancel
                    }
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("choose_current_keyboard_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.btn_choose_active_keyboard),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }

      // Test System Keyboard Card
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.test_card_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.test_card_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            if (statusState.systemTestText.isNotEmpty()) {
              GoldFocusableWrapper(shape = RoundedCornerShape(20.dp)) { focusModifier ->
                OutlinedButton(
                  onClick = onClearTestText,
                  modifier = focusModifier
                    .focusProperties {
                      left = FocusRequester.Cancel
                      right = FocusRequester.Cancel
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("clear_test_field_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(stringResource(R.string.playground_clear))
                }
              }
            }
          }

          var isEditingTestField by remember { mutableStateOf(false) }
          var isTestBoxFocused by remember { mutableStateOf(false) }
          var editFieldGainedFocus by remember { mutableStateOf(false) }
          var returnFocusToBrowseBox by remember { mutableStateOf(false) }
          val browseBoxFocusRequester = remember { FocusRequester() }
          val editFieldFocusRequester = remember { FocusRequester() }
          val keyboardController = LocalSoftwareKeyboardController.current

          LaunchedEffect(isEditingTestField) {
            if (isEditingTestField) {
              editFieldFocusRequester.requestFocus()
              keyboardController?.show()
            }
          }

          LaunchedEffect(isEditingTestField, returnFocusToBrowseBox) {
            if (!isEditingTestField && returnFocusToBrowseBox) {
              returnFocusToBrowseBox = false
              browseBoxFocusRequester.requestFocus()
            }
          }

          BackHandler(enabled = isEditingTestField) {
            keyboardController?.hide()
            returnFocusToBrowseBox = true
            isEditingTestField = false
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(browseBoxFocusRequester)
              .clip(RoundedCornerShape(12.dp))
              .then(
                if (isTestBoxFocused && !isEditingTestField) {
                  Modifier
                    .shadow(
                      elevation = 8.dp,
                      shape = RoundedCornerShape(12.dp),
                      ambientColor = BrightGold,
                      spotColor = BrightGold,
                    )
                    .border(3.dp, BrightGold, RoundedCornerShape(12.dp))
                } else {
                  Modifier
                }
              )
              .onFocusChanged { isTestBoxFocused = it.hasFocus }
              .then(
                if (!isEditingTestField) {
                  Modifier
                    .focusProperties {
                      left = FocusRequester.Cancel
                      right = FocusRequester.Cancel
                    }
                    .clickable {
                      editFieldGainedFocus = false
                      isEditingTestField = true
                    }
                    .testTag("system_ime_test_field")
                } else {
                  Modifier
                }
              )
              .padding(4.dp),
          ) {
            OutlinedTextField(
              value = statusState.systemTestText,
              onValueChange = onSystemTestTextChange,
              enabled = isEditingTestField,
              label = { Text(stringResource(R.string.playground_system_field_label)) },
              placeholder = { Text(stringResource(R.string.playground_system_field_placeholder)) },
              supportingText = {
                Text(
                  text = if (isEditingTestField) {
                    "Press Done or Back when finished testing."
                  } else {
                    "Press OK on your remote to bring up the keyboard."
                  },
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(
                onDone = {
                  keyboardController?.hide()
                  returnFocusToBrowseBox = true
                  isEditingTestField = false
                },
              ),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrightGold,
                unfocusedBorderColor = ObsidianCardBorder,
                focusedLabelColor = BrightGold,
                cursorColor = BrightGold,
                focusedSupportingTextColor = BrightGold,
                disabledTextColor = TextPrimary,
                disabledBorderColor = if (isTestBoxFocused) BrightGold else ObsidianCardBorder,
                disabledLabelColor = if (isTestBoxFocused) BrightGold else TextSecondary,
                disabledPlaceholderColor = TextMuted,
                disabledSupportingTextColor = if (isTestBoxFocused) BrightGold else TextMuted,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .then(
                  if (isEditingTestField) {
                    Modifier
                      .focusRequester(editFieldFocusRequester)
                      .onFocusChanged { state ->
                        if (state.hasFocus) {
                          editFieldGainedFocus = true
                        } else if (editFieldGainedFocus) {
                          isEditingTestField = false
                        }
                      }
                      .testTag("system_ime_test_field_editor")
                  } else {
                    Modifier
                  }
                ),
            )
          }
        }
      }

      // Appearance & Behavior Card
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
          Text(
            text = stringResource(R.string.settings_appearance_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = stringResource(R.string.settings_key_text_color),
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            val colorRequesters = remember { List(KeyTextColor.entries.size) { FocusRequester() } }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KeyTextColor.entries.forEachIndexed { index, colorOption ->
                OptionChip(
                  label = colorOption.label,
                  selected = settings.keyTextColor == colorOption,
                  accentColor = colorOption.color,
                  swatchColor = colorOption.color,
                  onClick = { onKeyTextColorSelected(colorOption) },
                  testTag = "key_text_color_${colorOption.name.lowercase()}",
                  chipModifier = Modifier
                    .focusRequester(colorRequesters[index])
                    .focusProperties {
                      left = if (index == 0) FocusRequester.Cancel else colorRequesters[index - 1]
                      right = if (index == KeyTextColor.entries.lastIndex) {
                        FocusRequester.Cancel
                      } else {
                        colorRequesters[index + 1]
                      }
                    },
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
            val opacityRequesters = remember { List(OverlayOpacity.entries.size) { FocusRequester() } }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OverlayOpacity.entries.forEachIndexed { index, opacity ->
                OptionChip(
                  label = opacity.label,
                  selected = settings.overlayOpacity == opacity,
                  accentColor = accentColor,
                  onClick = { onOverlayOpacitySelected(opacity) },
                  testTag = "opacity_option_${opacity.name.lowercase()}",
                  chipModifier = Modifier
                    .focusRequester(opacityRequesters[index])
                    .focusProperties {
                      left = if (index == 0) FocusRequester.Cancel else opacityRequesters[index - 1]
                      right = if (index == OverlayOpacity.entries.lastIndex) {
                        FocusRequester.Cancel
                      } else {
                        opacityRequesters[index + 1]
                      }
                    },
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
            val densityRequesters = remember { List(KeyDensity.entries.size) { FocusRequester() } }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KeyDensity.entries.forEachIndexed { index, density ->
                OptionChip(
                  label = density.label,
                  selected = settings.keyDensity == density,
                  accentColor = accentColor,
                  onClick = { onKeyDensitySelected(density) },
                  testTag = "density_option_${density.name.lowercase()}",
                  chipModifier = Modifier
                    .focusRequester(densityRequesters[index])
                    .focusProperties {
                      left = if (index == 0) FocusRequester.Cancel else densityRequesters[index - 1]
                      right = if (index == KeyDensity.entries.lastIndex) {
                        FocusRequester.Cancel
                      } else {
                        densityRequesters[index + 1]
                      }
                    },
                )
              }
            }
          }

          SettingToggleRow(
            title = stringResource(R.string.settings_suggestions_title),
            description = stringResource(R.string.settings_suggestions_desc),
            checked = settings.showSuggestions,
            accentColor = accentColor,
            onCheckedChange = onShowSuggestionsChanged,
            testTag = "toggle_suggestions",
          )
        }
      }

      // Switch System Keyboard Card
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianCardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Keyboard,
              contentDescription = null,
              tint = BrightGold,
            )
            Column {
              Text(
                text = "Switch Keyboard",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = "Switch between Lumina Keys TV and other installed keyboards.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }

          GoldFocusableWrapper(shape = RoundedCornerShape(24.dp)) { focusModifier ->
            Button(
              onClick = onSelectKeyboardClick,
              colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = ObsidianDeep,
              ),
              modifier = focusModifier
                .focusProperties {
                  left = FocusRequester.Cancel
                  right = FocusRequester.Cancel
                }
                .minimumInteractiveComponentSize()
                .testTag("switch_keyboard_section_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Keyboard,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Switch Keyboard",
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      // Automatic GitHub Releases Updater Card
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianCardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = null,
              tint = BrightGold,
            )
            Column {
              Text(
                text = stringResource(R.string.updater_card_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = "Current version: v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }

          val isChecking = statusState.updateCheckResult is UpdateCheckResult.Checking
          val isDownloading = statusState.updateInstallState is UpdateInstallState.Downloading
          val isPreparing = statusState.updateInstallState is UpdateInstallState.PreparingInstaller
          val isBusy = isDownloading || isPreparing
          val release = (statusState.updateCheckResult as? UpdateCheckResult.Success)?.release
          val isDownloadedForRelease = release != null && statusState.downloadedApkTag == release.tagName
          val hasUpdateActionButton = release != null && release.isNewerThanCurrent && release.apkDownloadUrl != null
          val checkUpdatesRequester = remember { FocusRequester() }
          val downloadUpdateRequester = remember { FocusRequester() }
          var moveFocusToUpdateOnCheck by remember { mutableStateOf(false) }

          LaunchedEffect(hasUpdateActionButton, isChecking, moveFocusToUpdateOnCheck) {
            if (moveFocusToUpdateOnCheck && !isChecking) {
              if (hasUpdateActionButton) {
                downloadUpdateRequester.requestFocus()
                moveFocusToUpdateOnCheck = false
              } else if (statusState.updateCheckResult !is UpdateCheckResult.Idle) {
                moveFocusToUpdateOnCheck = false
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GoldFocusableWrapper(shape = RoundedCornerShape(24.dp)) { focusModifier ->
              Button(
                onClick = {
                  moveFocusToUpdateOnCheck = true
                  onCheckForUpdatesClick()
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = accentColor,
                  contentColor = ObsidianDeep,
                ),
                modifier = focusModifier
                  .focusRequester(checkUpdatesRequester)
                  .focusProperties {
                    left = FocusRequester.Cancel
                    right = if (hasUpdateActionButton) downloadUpdateRequester else FocusRequester.Cancel
                  }
                  .minimumInteractiveComponentSize()
                  .testTag("check_updates_button"),
              ) {
                if (isChecking) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = ObsidianDeep,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Checking...", fontWeight = FontWeight.SemiBold)
                } else {
                  Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.updater_check_button),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            if (hasUpdateActionButton) {
              val actionRelease = release!!
              val actionUrl = actionRelease.apkDownloadUrl!!
              GoldFocusableWrapper(shape = RoundedCornerShape(24.dp)) { focusModifier ->
                Button(
                  onClick = {
                    if (!isBusy) {
                      if (isDownloadedForRelease) {
                        onRetryInstallClick()
                      } else {
                        onDownloadAndInstallClick(actionUrl, actionRelease.tagName)
                      }
                    }
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = BrightGold,
                    contentColor = ObsidianDeep,
                  ),
                  modifier = focusModifier
                    .focusRequester(downloadUpdateRequester)
                    .focusProperties {
                      left = checkUpdatesRequester
                      right = FocusRequester.Cancel
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("download_and_install_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.InstallMobile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = when {
                      isDownloading -> "Downloading..."
                      isPreparing -> "Opening Installer..."
                      isDownloadedForRelease -> "Install Update (${actionRelease.tagName})"
                      else -> "${stringResource(R.string.updater_install_button)} (${actionRelease.tagName})"
                    },
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            when (val result = statusState.updateCheckResult) {
              UpdateCheckResult.Idle,
              UpdateCheckResult.Checking -> Unit
              is UpdateCheckResult.Error -> {
                Text(
                  text = result.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = StatusWarning,
                  modifier = Modifier.align(Alignment.CenterVertically),
                )
              }
              is UpdateCheckResult.Success -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                  Icon(
                    imageVector = if (result.release.isNewerThanCurrent) {
                      Icons.Rounded.SystemUpdate
                    } else {
                      Icons.Rounded.CheckCircle
                    },
                    contentDescription = null,
                    tint = if (result.release.isNewerThanCurrent) BrightGold else StatusSuccess,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = if (result.release.isNewerThanCurrent) {
                      if (result.release.apkDownloadUrl != null) {
                        "Update available (${result.release.tagName})"
                      } else {
                        "Update available (${result.release.tagName} — no APK attached)"
                      }
                    } else {
                      "Up to date (${result.release.tagName})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (result.release.isNewerThanCurrent) BrightGold else StatusSuccess,
                  )
                }
              }
            }
          }

          when (val installState = statusState.updateInstallState) {
            is UpdateInstallState.Downloading -> {
              val pct = installState.progress
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (pct != null) {
                  LinearProgressIndicator(
                    progress = { pct },
                    color = BrightGold,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Text(
                    text = "Downloading APK (${(pct * 100).toInt()}%)...",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold,
                  )
                } else {
                  LinearProgressIndicator(
                    color = BrightGold,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Text(
                    text = "Downloading APK...",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold,
                  )
                }
              }
            }
            UpdateInstallState.NeedsInstallPermission -> {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f)),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Allow \"Install unknown apps\" for Lumina Keys to install the downloaded update in-app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                  )
                  val grantInstallRequester = remember { FocusRequester() }
                  val retryInstallRequester = remember { FocusRequester() }
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldFocusableWrapper(shape = RoundedCornerShape(24.dp)) { focusModifier ->
                      Button(
                        onClick = onGrantInstallPermissionClick,
                        colors = ButtonDefaults.buttonColors(
                          containerColor = StatusWarning,
                          contentColor = ObsidianDeep,
                        ),
                        modifier = focusModifier
                          .focusRequester(grantInstallRequester)
                          .focusProperties {
                            left = FocusRequester.Cancel
                            right = retryInstallRequester
                          }
                          .minimumInteractiveComponentSize()
                          .testTag("grant_install_permission_button"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Security,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow App Installs", fontWeight = FontWeight.SemiBold)
                      }
                    }
                    GoldFocusableWrapper(shape = RoundedCornerShape(24.dp)) { focusModifier ->
                      OutlinedButton(
                        onClick = onRetryInstallClick,
                        modifier = focusModifier
                          .focusRequester(retryInstallRequester)
                          .focusProperties {
                            left = grantInstallRequester
                            right = FocusRequester.Cancel
                          }
                          .minimumInteractiveComponentSize()
                          .testTag("retry_install_button"),
                      ) {
                        Text("Install Now")
                      }
                    }
                  }
                }
              }
            }
            is UpdateInstallState.Error -> {
              Text(
                text = installState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = StatusWarning,
              )
            }
            UpdateInstallState.PreparingInstaller -> {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                  color = BrightGold,
                  modifier = Modifier.fillMaxWidth(),
                )
                Text(
                  text = "Preparing package installer...",
                  style = MaterialTheme.typography.labelSmall,
                  color = BrightGold,
                )
              }
            }
            UpdateInstallState.DownloadedReady -> {
              Text(
                text = "Update downloaded. Select Install Update above to launch the installer.",
                style = MaterialTheme.typography.labelSmall,
                color = BrightGold,
              )
            }
            UpdateInstallState.ReadyToInstall -> {
              Text(
                text = "Package installer launched. Confirm Install to upgrade in place.",
                style = MaterialTheme.typography.labelSmall,
                color = StatusSuccess,
              )
            }
            UpdateInstallState.Idle -> Unit
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

/**
 * Wraps TV-focusable Material buttons so D-pad remote selection displays a bright gold ring
 * and subtle scale lift unmistakably across the living room.
 */
@Composable
private fun GoldFocusableWrapper(
  shape: Shape,
  modifier: Modifier = Modifier,
  content: @Composable (Modifier) -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.03f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "tv_btn_scale",
  )
  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier
            .shadow(
              elevation = 10.dp,
              shape = shape,
              ambientColor = BrightGold,
              spotColor = BrightGold,
            )
            .border(width = 3.dp, color = BrightGold, shape = shape)
        } else {
          Modifier
        }
      )
      .padding(4.dp),
  ) {
    content(Modifier.onFocusChanged { isFocused = it.hasFocus })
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
  chipModifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "chip_scale",
  )
  val shape = RoundedCornerShape(12.dp)

  Surface(
    shape = shape,
    color = when {
      isFocused -> BrightGoldSurface
      selected -> accentColor.copy(alpha = 0.18f)
      else -> ObsidianElevated
    },
    border = BorderStroke(
      width = when {
        isFocused -> 3.dp
        selected -> 2.dp
        else -> 1.dp
      },
      color = when {
        isFocused -> BrightGold
        selected -> accentColor
        else -> ObsidianCardBorder
      },
    ),
    modifier = Modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier.shadow(elevation = 8.dp, shape = shape, ambientColor = BrightGold, spotColor = BrightGold)
        } else {
          Modifier
        }
      )
      .minimumInteractiveComponentSize()
      .clip(shape)
      .then(chipModifier)
      .onFocusChanged { isFocused = it.hasFocus }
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
        color = if (isFocused) BrightGold else if (selected) TextPrimary else TextSecondary,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SettingToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  accentColor: Color,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.02f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "toggle_scale",
  )
  val shape = RoundedCornerShape(14.dp)

  Surface(
    shape = shape,
    color = if (isFocused) BrightGoldSurface else ObsidianElevated,
    border = BorderStroke(
      width = if (isFocused) 3.dp else 1.dp,
      color = if (isFocused) BrightGold else ObsidianCardBorder,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier.shadow(elevation = 8.dp, shape = shape, ambientColor = BrightGold, spotColor = BrightGold)
        } else {
          Modifier
        }
      )
      .clip(shape)
      .focusProperties {
        left = FocusRequester.Cancel
        right = FocusRequester.Cancel
      }
      .onFocusChanged { isFocused = it.hasFocus }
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
          color = if (isFocused) BrightGold else TextPrimary,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(checkedTrackColor = if (isFocused) BrightGold else accentColor),
      )
    }
  }
}

@Composable
private fun StatusBadgePill(
  isEnabled: Boolean,
  isDefault: Boolean,
  accentColor: Color,
) {
  val (label, color) = when {
    isEnabled && isDefault -> "Active System IME" to StatusSuccess
    isEnabled -> "Enabled (Not Active)" to StatusWarning
    else -> "Not Yet Enabled" to CyanElectric
  }
  Surface(
    shape = CircleShape,
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(color),
      )
      Text(
        text = label,
        color = if (isEnabled && isDefault) StatusSuccess else accentColor,
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun SetupStepItem(
  title: String,
  description: String,
  completed: Boolean,
  statusText: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ObsidianElevated,
    border = BorderStroke(
      width = 1.dp,
      color = if (completed) StatusSuccess.copy(alpha = 0.5f) else ObsidianCardBorder,
    ),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (completed) StatusSuccess else accentColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
      }
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelSmall,
        color = if (completed) StatusSuccess else TextMuted,
      )
    }
  }
}
