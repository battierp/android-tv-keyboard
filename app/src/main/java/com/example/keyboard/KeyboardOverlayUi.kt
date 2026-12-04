package com.example.keyboard

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.KeyboardSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KeyBorderSubtle
import com.example.ui.theme.KeyDefaultSurface
import com.example.ui.theme.KeySpecialSurface
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun KeyboardOverlayUi(
  uiState: KeyboardUiState,
  settings: KeyboardSettings,
  controller: KeyboardController,
  modifier: Modifier = Modifier,
) {
  val accentColor = settings.focusAccent.color
  val focusedBg = settings.focusAccent.focusedBg
  val backdropColor = ObsidianDeep.copy(alpha = settings.overlayOpacity.alpha)
  val keyHeight = settings.keyDensity.keyHeightDp.dp

  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            backdropColor.copy(alpha = (settings.overlayOpacity.alpha - 0.06f).coerceAtLeast(0.65f)),
            backdropColor,
          )
        )
      )
      .border(width = 1.dp, color = Color(0x2EFFFFFF))
      .padding(horizontal = 16.dp, vertical = 8.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 980.dp)
        .align(Alignment.Center),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // Top Suggestion + Voice + Quick Utility Strip (34.dp height = 80% of 42.dp)
      SuggestionAndUtilityBar(
        uiState = uiState,
        settings = settings,
        accentColor = accentColor,
        focusedBg = focusedBg,
        onSuggestionClick = { controller.onSuggestionClicked(it) },
        onVoiceClick = { controller.onVoiceInputClicked() },
        onSwitchImeClick = { controller.onSwitchImeClicked() },
        onSettingsClick = { controller.onSettingsClicked() },
      )

      // 5-Row Keyboard Grid with Anchored Mini-Popup Overlay
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val gridWidthPx = with(density) { maxWidth.toPx() }
        val keyHeightPx = with(density) { keyHeight.toPx() }
        val rowGapPx = with(density) { 5.dp.toPx() }

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          TvKeyboardLayout.rows.forEachIndexed { rowIdx, rowKeys ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              rowKeys.forEachIndexed { colIdx, keySpec ->
                val isFocused = uiState.focusZone == FocusZone.KEYS &&
                  uiState.focusedRow == rowIdx &&
                  uiState.focusedCol == colIdx
                val isPressed = uiState.activePressedKeyId == keySpec.id

                KeyboardKeycap(
                  keySpec = keySpec,
                  rowIdx = rowIdx,
                  shiftState = uiState.shiftState,
                  imeActionLabel = uiState.imeActionLabel,
                  isFocused = isFocused,
                  isPressed = isPressed,
                  accentColor = accentColor,
                  focusedBg = focusedBg,
                  modifier = Modifier
                    .weight(keySpec.weight)
                    .height(keyHeight)
                    .testTag(keySpec.id)
                    .pointerInput(rowIdx, colIdx) {
                      awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        controller.onKeyPressDown(rowIdx, colIdx)
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                          controller.onKeyPressUp(rowIdx, colIdx)
                        } else {
                          controller.cancelPress()
                        }
                      }
                    },
                )
              }
            }
          }
        }

        // Floating Mini-Popup directly above the anchored key (e.g., 1/! .. 0/))
        val popup = uiState.miniPopup
        androidx.compose.animation.AnimatedVisibility(
          visible = popup != null,
          enter = fadeIn() + scaleIn(initialScale = 0.85f),
          exit = fadeOut() + scaleOut(targetScale = 0.9f),
          modifier = Modifier
            .zIndex(20f)
            .offset {
              if (popup == null) {
                IntOffset.Zero
              } else {
                val anchorRowKeys = TvKeyboardLayout.rows[popup.anchorRow]
                val totalWeight = anchorRowKeys.sumOf { it.weight.toDouble() }.toFloat()
                var weightBefore = 0f
                for (i in 0 until popup.anchorCol) {
                  weightBefore += anchorRowKeys[i].weight
                }
                val cols = popup.columns.coerceAtLeast(1)
                val popupRows = ((popup.options.size + cols - 1) / cols).coerceAtLeast(1)
                val centerFrac = (weightBefore + anchorRowKeys[popup.anchorCol].weight / 2f) / totalWeight
                val popupEstWidthPx = with(density) { (cols * 43 + 12).dp.toPx() }
                val rawX = (centerFrac * gridWidthPx - popupEstWidthPx / 2f)
                  .coerceIn(0f, (gridWidthPx - popupEstWidthPx).coerceAtLeast(0f))
                val rowTopPx = popup.anchorRow * (keyHeightPx + rowGapPx)
                val popupHeightPx = with(density) { (popupRows * 43 + 10).dp.toPx() }
                val rawY = (rowTopPx - popupHeightPx - with(density) { 5.dp.toPx() })
                  .coerceAtLeast(with(density) { (-48).dp.toPx() })
                IntOffset(rawX.roundToInt(), rawY.roundToInt())
              }
            },
        ) {
          if (popup != null) {
            MiniPopupOverlay(
              popup = popup,
              accentColor = accentColor,
              focusedBg = focusedBg,
              onSelect = { controller.commitMiniPopupSelection(it) },
            )
          }
        }
      }

      // Bottom D-Pad Shortcut Legend Strip
      if (settings.enableQuickShortcuts && settings.showShortcutLegend) {
        ShortcutLegendStrip(accentColor = accentColor)
      }
    }
  }
}

@Composable
private fun SuggestionAndUtilityBar(
  uiState: KeyboardUiState,
  settings: KeyboardSettings,
  accentColor: Color,
  focusedBg: Color,
  onSuggestionClick: (Int) -> Unit,
  onVoiceClick: () -> Unit,
  onSwitchImeClick: () -> Unit,
  onSettingsClick: () -> Unit,
) {
  val suggestions = if (settings.showSuggestions) uiState.suggestions else emptyList()
  val isSuggestionZone = uiState.focusZone == FocusZone.SUGGESTIONS

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(34.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (uiState.shortcutBannerMessage != null) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.20f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor),
      ) {
        Text(
          text = uiState.shortcutBannerMessage,
          color = accentColor,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    Row(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (settings.showSuggestions) {
        suggestions.forEachIndexed { index, word ->
          val focused = isSuggestionZone && uiState.focusedSuggestionIndex == index
          val isPrimary = index == 0 && uiState.composingWord.isNotEmpty()
          Box(
            modifier = Modifier
              .weight(1f)
              .height(29.dp)
              .clip(RoundedCornerShape(15.dp))
              .background(
                when {
                  focused -> focusedBg
                  isPrimary -> ObsidianElevated
                  else -> KeyDefaultSurface
                }
              )
              .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                  focused -> accentColor
                  isPrimary -> accentColor.copy(alpha = 0.45f)
                  else -> KeyBorderSubtle
                },
                shape = RoundedCornerShape(15.dp),
              )
              .clickable { onSuggestionClick(index) }
              .padding(horizontal = 10.dp)
              .testTag("suggestion_chip_$index"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = word,
              color = if (focused || isPrimary) TextPrimary else TextSecondary,
              fontFamily = PlusJakartaSansFontFamily,
              fontWeight = if (isPrimary || focused) FontWeight.SemiBold else FontWeight.Medium,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        Text(
          text = "Lumina Keys TV",
          color = TextMuted,
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(start = 4.dp),
        )
      }
    }

    val voiceIdx = suggestions.size
    val switchIdx = suggestions.size + 1
    val settingsIdx = suggestions.size + 2
    val isVoiceFocused = isSuggestionZone && uiState.focusedSuggestionIndex == voiceIdx
    val isVoiceActive = uiState.isVoiceListening

    // Microphone voice input button between word suggestions and the 2 right-side settings buttons
    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(CircleShape)
        .background(
          when {
            isVoiceActive -> StatusWarning.copy(alpha = 0.28f)
            isVoiceFocused -> focusedBg
            else -> KeySpecialSurface
          }
        )
        .border(
          width = if (isVoiceFocused || isVoiceActive) 2.dp else 1.dp,
          color = when {
            isVoiceActive -> StatusWarning
            isVoiceFocused -> accentColor
            else -> KeyBorderSubtle
          },
          shape = CircleShape,
        )
        .clickable(onClick = onVoiceClick)
        .testTag("ime_voice_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isVoiceActive) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
        contentDescription = stringResource(R.string.cd_voice_input),
        tint = when {
          isVoiceActive -> StatusWarning
          isVoiceFocused -> accentColor
          else -> TextPrimary
        },
        modifier = Modifier.size(17.dp),
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UtilityIconButton(
        focused = isSuggestionZone && uiState.focusedSuggestionIndex == switchIdx,
        accentColor = accentColor,
        focusedBg = focusedBg,
        contentDescription = stringResource(R.string.cd_switch_keyboard),
        onClick = onSwitchImeClick,
        modifier = Modifier.testTag("ime_switch_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Keyboard,
          contentDescription = null,
          tint = if (isSuggestionZone && uiState.focusedSuggestionIndex == switchIdx) accentColor else TextSecondary,
          modifier = Modifier.size(16.dp),
        )
      }

      UtilityIconButton(
        focused = isSuggestionZone && uiState.focusedSuggestionIndex == settingsIdx,
        accentColor = accentColor,
        focusedBg = focusedBg,
        contentDescription = stringResource(R.string.cd_open_settings),
        onClick = onSettingsClick,
        modifier = Modifier.testTag("ime_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = if (isSuggestionZone && uiState.focusedSuggestionIndex == settingsIdx) accentColor else TextSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun UtilityIconButton(
  focused: Boolean,
  accentColor: Color,
  focusedBg: Color,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: @Composable () -> Unit,
) {
  Box(
    modifier = modifier
      .size(30.dp)
      .clip(CircleShape)
      .background(if (focused) focusedBg else KeySpecialSurface)
      .border(
        width = if (focused) 2.dp else 1.dp,
        color = if (focused) accentColor else KeyBorderSubtle,
        shape = CircleShape,
      )
      .clickable(onClick = onClick)
      .testTag("utility_$contentDescription"),
    contentAlignment = Alignment.Center,
  ) {
    icon()
  }
}

@Composable
private fun KeyboardKeycap(
  keySpec: KeySpec,
  rowIdx: Int,
  shiftState: ShiftState,
  imeActionLabel: ImeActionLabel,
  isFocused: Boolean,
  isPressed: Boolean,
  accentColor: Color,
  focusedBg: Color,
  modifier: Modifier = Modifier,
) {
  val scale by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.94f
      isFocused -> 1.06f
      else -> 1f
    },
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "key_scale",
  )

  val isPrimaryAction = keySpec.action == KeyAction.PrimaryAction
  val isShiftActive = keySpec.action == KeyAction.CaseToggle && shiftState != ShiftState.OFF

  val bgColor = when {
    isFocused -> focusedBg
    isPrimaryAction -> accentColor.copy(alpha = 0.24f)
    isShiftActive -> accentColor.copy(alpha = 0.20f)
    keySpec.isSpecial -> KeySpecialSurface
    else -> KeyDefaultSurface
  }

  val borderColor = when {
    isFocused -> accentColor
    isPrimaryAction -> accentColor.copy(alpha = 0.6f)
    isShiftActive -> accentColor.copy(alpha = 0.65f)
    else -> KeyBorderSubtle
  }

  val shape = RoundedCornerShape(9.dp)
  val isTopNumberRow = rowIdx == 0

  Box(
    modifier = modifier
      .zIndex(if (isFocused) 4f else 0f)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = accentColor,
            spotColor = accentColor,
          )
        } else {
          Modifier
        }
      )
      .clip(shape)
      .background(bgColor)
      .border(
        width = if (isFocused) 2.5.dp else 1.dp,
        color = borderColor,
        shape = shape,
      ),
  ) {
    // Secondary symbol preview: 50% bigger (15.sp) on the top number row
    if (keySpec.secondaryHint != null) {
      Text(
        text = keySpec.secondaryHint,
        color = if (isFocused) accentColor else TextSecondary,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = if (isTopNumberRow) 15.sp else 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = if (isTopNumberRow) 1.dp else 2.dp, end = 6.dp),
      )
    }

    // Center / Bottom-Start key content
    val hasTopNumberPreview = isTopNumberRow && keySpec.secondaryHint != null
    Box(
      modifier = Modifier
        .matchParentSize()
        .padding(
          start = if (hasTopNumberPreview) 8.dp else 4.dp,
          end = 4.dp,
          bottom = if (hasTopNumberPreview) 2.dp else 0.dp,
        ),
      contentAlignment = if (hasTopNumberPreview) Alignment.BottomStart else Alignment.Center,
    ) {
      when (val action = keySpec.action) {
        is KeyAction.Character -> {
          val display = when (shiftState) {
            ShiftState.OFF -> action.lower
            ShiftState.SHIFT, ShiftState.CAPS_LOCK -> action.upper
          }
          Text(
            text = display,
            color = TextPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (hasTopNumberPreview) 21.sp else 22.sp,
            lineHeight = 23.sp,
            maxLines = 1,
          )
        }
        is KeyAction.SymbolPicker -> {
          Text(
            text = keySpec.primaryLabel,
            color = if (isFocused) accentColor else TextPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
          )
        }
        KeyAction.CaseToggle -> {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                Icons.Rounded.KeyboardCapslock
              } else {
                Icons.Rounded.ArrowUpward
              },
              contentDescription = stringResource(R.string.cd_shift_key),
              tint = if (isShiftActive || isFocused) accentColor else TextPrimary,
              modifier = Modifier.size(18.dp),
            )
            if (shiftState != ShiftState.OFF) {
              Spacer(modifier = Modifier.height(1.dp))
              Box(
                modifier = Modifier
                  .size(width = 10.dp, height = 2.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
            }
          }
        }
        KeyAction.Backspace -> {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = stringResource(R.string.cd_backspace_key),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
        KeyAction.CursorLeft -> {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_cursor_left),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        KeyAction.CursorRight -> {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_cursor_right),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        KeyAction.Space -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .width(44.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isFocused) accentColor else TextMuted.copy(alpha = 0.6f)),
            )
            Text(
              text = "SPACE",
              color = if (isFocused) TextPrimary else TextSecondary,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        KeyAction.PrimaryAction -> {
          val icon = when (imeActionLabel) {
            ImeActionLabel.SEARCH -> Icons.Rounded.Search
            ImeActionLabel.GO, ImeActionLabel.NEXT -> Icons.Rounded.ArrowForward
            ImeActionLabel.SEND -> Icons.AutoMirrored.Rounded.Send
            ImeActionLabel.DONE -> Icons.Rounded.Check
            ImeActionLabel.ENTER -> Icons.AutoMirrored.Rounded.KeyboardReturn
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = imeActionLabel.label,
              tint = if (isFocused) TextPrimary else accentColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = imeActionLabel.label,
              color = TextPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniPopupOverlay(
  popup: MiniPopupState,
  accentColor: Color,
  focusedBg: Color,
  onSelect: (Int) -> Unit,
) {
  val cols = popup.columns.coerceAtLeast(1)
  val rows = popup.options.chunked(cols)

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color(0xF5151D2B),
    shadowElevation = 12.dp,
    border = androidx.compose.foundation.BorderStroke(1.5.dp, accentColor),
    modifier = Modifier.testTag("mini_popup_overlay"),
  ) {
    Column(
      modifier = Modifier.padding(5.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      rows.forEachIndexed { rowIndex, rowOptions ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          rowOptions.forEachIndexed { colIndex, symbol ->
            val flatIndex = rowIndex * cols + colIndex
            val selected = flatIndex == popup.selectedIndex
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) focusedBg else KeyDefaultSurface)
                .border(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) accentColor else KeyBorderSubtle,
                  shape = RoundedCornerShape(8.dp),
                )
                .clickable { onSelect(flatIndex) }
                .testTag("mini_popup_option_$flatIndex"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = symbol,
                color = if (selected) TextPrimary else TextSecondary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShortcutLegendStrip(accentColor: Color) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 1.dp, start = 4.dp, end = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "HOLD 1–0: ! @ # $ % ^ & * ( )",
      color = TextMuted,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 9.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = "HOLD ⌫ / REW: DEL WORD  •  HOLD SPACE / FF: QUICK",
      color = accentColor.copy(alpha = 0.78f),
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 9.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
