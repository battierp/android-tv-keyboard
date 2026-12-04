package com.example.ui.companion

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KeyboardSettings
import com.example.keyboard.KeyboardController
import com.example.keyboard.KeyboardOverlayUi
import com.example.keyboard.KeyboardUiState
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

@Composable
fun SetupAndPlaygroundScreen(
  statusState: CompanionStatusUiState,
  keyboardUiState: KeyboardUiState,
  settings: KeyboardSettings,
  playgroundController: KeyboardController,
  onEnableKeyboardClick: () -> Unit,
  onSelectKeyboardClick: () -> Unit,
  onRefreshStatusClick: () -> Unit,
  onToggleDpadCapture: (Boolean) -> Unit,
  onClearPlayground: () -> Unit,
  onSystemTestTextChange: (String) -> Unit,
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
      )
      .onPreviewKeyEvent { keyEvent ->
        if (!statusState.dpadCaptureActive) return@onPreviewKeyEvent false
        val native = keyEvent.nativeKeyEvent
        when (keyEvent.type) {
          KeyEventType.KeyDown -> {
            when (native.keyCode) {
              AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                playgroundController.moveFocusUp()
                true
              }
              AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                playgroundController.moveFocusDown()
                true
              }
              AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                playgroundController.moveFocusLeft()
                true
              }
              AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                playgroundController.moveFocusRight()
                true
              }
              AndroidKeyEvent.KEYCODE_DPAD_CENTER,
              AndroidKeyEvent.KEYCODE_ENTER,
              AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (native.repeatCount == 0) playgroundController.onFocusedPressDown()
                true
              }
              AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> {
                if (native.repeatCount == 0) {
                  playgroundController.handleRemoteShortcut(KeyboardController.RemoteShortcut.DELETE_WORD)
                }
                true
              }
              AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                if (native.repeatCount == 0) {
                  playgroundController.handleRemoteShortcut(KeyboardController.RemoteShortcut.QUICK_SPACE)
                }
                true
              }
              AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (native.repeatCount == 0) {
                  playgroundController.handleRemoteShortcut(KeyboardController.RemoteShortcut.TOGGLE_CASE)
                }
                true
              }
              AndroidKeyEvent.KEYCODE_BACK,
              AndroidKeyEvent.KEYCODE_ESCAPE -> {
                if (native.repeatCount == 0) {
                  if (!playgroundController.dismissMiniPopup()) {
                    onToggleDpadCapture(false)
                  }
                }
                true
              }
              else -> false
            }
          }
          KeyEventType.KeyUp -> {
            when (native.keyCode) {
              AndroidKeyEvent.KEYCODE_DPAD_CENTER,
              AndroidKeyEvent.KEYCODE_ENTER,
              AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                playgroundController.onFocusedPressUp()
                true
              }
              AndroidKeyEvent.KEYCODE_DPAD_UP,
              AndroidKeyEvent.KEYCODE_DPAD_DOWN,
              AndroidKeyEvent.KEYCODE_DPAD_LEFT,
              AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
              AndroidKeyEvent.KEYCODE_BACK,
              AndroidKeyEvent.KEYCODE_ESCAPE -> true
              else -> false
            }
          }
          else -> false
        }
      },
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
          Spacer(modifier = Modifier.height(6.dp))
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

      // Google TV Activation Wizard Card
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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.setup_card_title),
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            OutlinedButton(
              onClick = onRefreshStatusClick,
              modifier = Modifier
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

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = onEnableKeyboardClick,
              colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = ObsidianDeep,
              ),
              modifier = Modifier
                .weight(1f)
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

            FilledTonalButton(
              onClick = onSelectKeyboardClick,
              enabled = statusState.isImeEnabled,
              modifier = Modifier
                .weight(1f)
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

      // Live D-Pad Keyboard Playground Card
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
          width = if (statusState.dpadCaptureActive) 2.dp else 1.dp,
          color = if (statusState.dpadCaptureActive) accentColor else ObsidianCardBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.playground_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = stringResource(R.string.playground_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Gamepad,
                  contentDescription = null,
                  tint = if (statusState.dpadCaptureActive) accentColor else TextSecondary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "D-Pad Capture",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (statusState.dpadCaptureActive) accentColor else TextSecondary,
                )
                Switch(
                  checked = statusState.dpadCaptureActive,
                  onCheckedChange = onToggleDpadCapture,
                  colors = SwitchDefaults.colors(checkedTrackColor = accentColor),
                  modifier = Modifier.testTag("dpad_capture_switch"),
                )
              }

              OutlinedButton(
                onClick = onClearPlayground,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("clear_playground_button"),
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

          // Playground Display Box with live caret indicator
          val textVal = statusState.playgroundValue
          val caretPos = textVal.selection.start.coerceIn(0, textVal.text.length)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianDeep,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("playground_output_box"),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = buildAnnotatedString {
                  if (textVal.text.isEmpty()) {
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                      append("|")
                    }
                    withStyle(SpanStyle(color = TextMuted)) {
                      append(" Start typing or hold 1–0 to test ! @ # $ % ^ & * ( )")
                    }
                  } else {
                    append(textVal.text.substring(0, caretPos))
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                      append("|")
                    }
                    append(textVal.text.substring(caretPos))
                  }
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              if (statusState.playgroundSubmittedText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Submitted Search: \"${statusState.playgroundSubmittedText}\"",
                  fontFamily = JetBrainsMonoFontFamily,
                  color = StatusSuccess,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }

          // Embedded Live Keyboard UI
          KeyboardOverlayUi(
            uiState = keyboardUiState,
            settings = settings,
            controller = playgroundController,
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .testTag("playground_keyboard_overlay"),
          )

          // Native Android TextField for testing the real system IME once enabled
          OutlinedTextField(
            value = statusState.systemTestText,
            onValueChange = onSystemTestTextChange,
            label = { Text(stringResource(R.string.playground_system_field_label)) },
            placeholder = { Text(stringResource(R.string.playground_system_field_placeholder)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = accentColor,
              unfocusedBorderColor = ObsidianCardBorder,
              focusedLabelColor = accentColor,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("system_ime_test_field"),
          )
        }
      }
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
