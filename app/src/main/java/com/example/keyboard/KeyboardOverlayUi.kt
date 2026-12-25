package com.example.keyboard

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.PureWhiteFocus
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val X_HEIGHT_LOWER_CHARS = setOf('a', 'c', 'e', 'm', 'n', 'o', 'r', 's', 'u', 'v', 'w', 'x', 'z')
private val SHORT_ASCENDER_OR_DESCENDER_CHARS = setOf('g', 'p', 'q', 't', 'y')
private val WIDE_LETTER_KEYS = setOf('m', 'w')
private val NARROW_LETTER_KEYS = setOf('c', 'f', 'i', 'j', 'l', 'r', 's', 't', 'v', 'z')

@Composable
fun KeyboardOverlayUi(
  uiState: KeyboardUiState,
  settings: KeyboardSettings,
  controller: KeyboardController,
  modifier: Modifier = Modifier,
) {
  val accentColor = PureWhiteFocus
  val focusedBg = Color(0xFF2B3547)
  val keyTextColor = settings.keyTextColor.color
  val panelAlpha = settings.overlayOpacity.alpha
  val keySurfaceAlpha = (panelAlpha * 0.55f).coerceIn(0.30f, 0.68f)
  val keyHeight = settings.keyDensity.keyHeightDp.dp
  val contentScale = settings.keyDensity.contentScale
  val widthFraction = settings.keyDensity.widthFraction
  val panelShape = if (widthFraction < 1f) {
    RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
  } else {
    RectangleShape
  }
  val requiredAboveRow0Dp = 38f * contentScale + 19f
  val panelAboveRow0Dp = 8f + if (settings.showSuggestions) 39f else 0f
  val popupHeadroomDp = (requiredAboveRow0Dp - panelAboveRow0Dp).coerceAtLeast(0f)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = popupHeadroomDp.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(widthFraction)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(
              ObsidianDeep.copy(alpha = (panelAlpha - 0.06f).coerceAtLeast(0.48f)),
              ObsidianDeep.copy(alpha = panelAlpha),
            )
          ),
          shape = panelShape,
        )
        .border(width = 1.dp, color = Color(0x2EFFFFFF), shape = panelShape)
        .padding(horizontal = (16f * contentScale).coerceAtLeast(10f).dp, vertical = 8.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.Center),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        // Static-height Suggestion / Status Strip when enabled so suggestions appearing and
        // disappearing never shift or resize the keyboard keys below.
        val activePopup = uiState.miniPopup
        if (settings.showSuggestions) {
          SuggestionBar(
            uiState = uiState,
            accentColor = accentColor,
            focusedBg = focusedBg,
            contentScale = contentScale,
            keySurfaceAlpha = keySurfaceAlpha,
            modifier = Modifier.graphicsLayer {
              alpha = if (activePopup != null) 0.22f else 1f
            },
            onSuggestionClick = { controller.onSuggestionClicked(it) },
          )
        }

        // 5-Row Keyboard Grid with Anchored Mini-Popup Overlay
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val density = LocalDensity.current
          val gridWidthPx = with(density) { maxWidth.toPx() }
          val keyHeightPx = with(density) { keyHeight.toPx() }
          val rowGapPx = with(density) { 5.dp.toPx() }
          val isPopupOptionFocused = activePopup != null && activePopup.selectedIndex >= 0

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            TvKeyboardLayout.rows.forEachIndexed { rowIdx, rowKeys ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy((6f * contentScale).coerceAtLeast(4f).dp),
              ) {
                rowKeys.forEachIndexed { colIdx, keySpec ->
                  val isPopupAnchor = activePopup != null &&
                    activePopup.anchorRow == rowIdx &&
                    activePopup.anchorCol == colIdx
                  val isFocused = uiState.focusZone == FocusZone.KEYS &&
                    uiState.focusedRow == rowIdx &&
                    uiState.focusedCol == colIdx &&
                    !isPopupOptionFocused
                  val isPressed = uiState.activePressedKeyId == keySpec.id
                  val isDimmed = activePopup != null && !isPopupAnchor

                  KeyboardKeycap(
                    keySpec = keySpec,
                    rowIdx = rowIdx,
                    shiftState = uiState.shiftState,
                    imeActionLabel = uiState.imeActionLabel,
                    isVoiceListening = uiState.isVoiceListening,
                    isFocused = isFocused,
                    isPressed = isPressed,
                    isDimmed = isDimmed,
                    isPopupAnchor = isPopupAnchor,
                    accentColor = accentColor,
                    focusedBg = focusedBg,
                    keyTextColor = keyTextColor,
                    contentScale = contentScale,
                    keySurfaceAlpha = keySurfaceAlpha,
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

          // Floating Mini-Popup always opens directly above the anchored key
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
                  val popupCellDp = 38f * contentScale
                  val maxOptionLen = popup.options.maxOfOrNull { it.length } ?: 1
                  val extraWidthDp = if (maxOptionLen > 1) (maxOptionLen * 8f + 10f) * contentScale else 0f
                  val popupEstWidthPx = with(density) { (cols * (popupCellDp + 5f) + 12f + extraWidthDp).dp.toPx() }
                  val rawX = (centerFrac * gridWidthPx - popupEstWidthPx / 2f)
                    .coerceIn(0f, (gridWidthPx - popupEstWidthPx).coerceAtLeast(0f))
                  val rowTopPx = popup.anchorRow * (keyHeightPx + rowGapPx)
                  val popupHeightPx = with(density) { (popupRows * popupCellDp + (popupRows - 1) * 5f + 10f).dp.toPx() }
                  val totalAboveGridPx = with(density) { (panelAboveRow0Dp + popupHeadroomDp).dp.toPx() }
                  val minSafeYPx = -totalAboveGridPx + with(density) { 2.dp.toPx() }
                  val rawY = (rowTopPx - popupHeightPx - rowGapPx).coerceAtLeast(minSafeYPx)
                  IntOffset(rawX.roundToInt(), rawY.roundToInt())
                }
              },
          ) {
            if (popup != null) {
              MiniPopupOverlay(
                popup = popup,
                accentColor = accentColor,
                focusedBg = focusedBg,
                contentScale = contentScale,
                onSelect = { controller.commitMiniPopupSelection(it) },
              )
            }
          }
        }
      }

      if (!settings.showSuggestions) {
        uiState.shortcutBannerMessage?.let { message ->
          StatusBannerPill(
            message = message,
            accentColor = accentColor,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .zIndex(15f),
          )
        }
      }
    }
  }
}

@Composable
private fun SuggestionBar(
  uiState: KeyboardUiState,
  accentColor: Color,
  focusedBg: Color,
  contentScale: Float,
  keySurfaceAlpha: Float,
  modifier: Modifier = Modifier,
  onSuggestionClick: (Int) -> Unit,
) {
  val suggestions = uiState.suggestions
  val isSuggestionZone = uiState.focusZone == FocusZone.SUGGESTIONS

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(34.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (uiState.shortcutBannerMessage != null) {
      StatusBannerPill(
        message = uiState.shortcutBannerMessage,
        accentColor = accentColor,
      )
    }

    Row(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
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
                isPrimary -> ObsidianElevated.copy(alpha = (keySurfaceAlpha + 0.18f).coerceAtMost(0.92f))
                else -> KeyDefaultSurface.copy(alpha = keySurfaceAlpha)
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
            fontSize = (13f * contentScale.coerceIn(0.92f, 1.15f)).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun StatusBannerPill(
  message: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = accentColor.copy(alpha = 0.20f),
    border = androidx.compose.foundation.BorderStroke(1.dp, accentColor),
    modifier = modifier,
  ) {
    Text(
      text = message,
      color = accentColor,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.sp,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun KeyboardKeycap(
  keySpec: KeySpec,
  rowIdx: Int,
  shiftState: ShiftState,
  imeActionLabel: ImeActionLabel,
  isVoiceListening: Boolean,
  isFocused: Boolean,
  isPressed: Boolean,
  isDimmed: Boolean,
  isPopupAnchor: Boolean,
  accentColor: Color,
  focusedBg: Color,
  keyTextColor: Color,
  contentScale: Float,
  keySurfaceAlpha: Float,
  modifier: Modifier = Modifier,
) {
  val scale = when {
    isPressed -> 0.94f
    isFocused -> 1.06f
    else -> 1f
  }

  val isPrimaryAction = keySpec.action == KeyAction.PrimaryAction
  val isShiftActive = keySpec.action == KeyAction.CaseToggle && shiftState != ShiftState.OFF
  val isVoiceActive = keySpec.action == KeyAction.VoiceInput && isVoiceListening

  val bgColor = when {
    isVoiceActive -> StatusWarning.copy(alpha = 0.24f)
    isFocused -> focusedBg
    isPopupAnchor -> ObsidianElevated
    isPrimaryAction -> accentColor.copy(alpha = 0.24f)
    isShiftActive -> accentColor.copy(alpha = 0.20f)
    keySpec.isSpecial -> KeySpecialSurface.copy(alpha = keySurfaceAlpha)
    else -> KeyDefaultSurface.copy(alpha = keySurfaceAlpha)
  }

  val borderColor = when {
    isVoiceActive -> StatusWarning
    isFocused -> accentColor
    isPopupAnchor -> accentColor.copy(alpha = 0.55f)
    isPrimaryAction -> accentColor.copy(alpha = 0.6f)
    isShiftActive -> accentColor.copy(alpha = 0.65f)
    else -> KeyBorderSubtle
  }

  val shape = RoundedCornerShape(9.dp)
  val isTopNumberRow = rowIdx == 0

  Box(
    modifier = modifier
      .zIndex(if (isFocused || isPopupAnchor) 4f else 0f)
      .then(
        if (isFocused || isPressed || isDimmed) {
          Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (isDimmed) 0.22f else 1f
          }
        } else {
          Modifier
        }
      )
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
    // Secondary symbol/capital preview: scales proportionally with KeyDensity and available key space
    if (keySpec.secondaryHint != null) {
      val baseKeyChar = keySpec.primaryLabel.firstOrNull()?.lowercaseChar()
      val isSingleLetterHint = keySpec.secondaryHint.length == 1 && baseKeyChar != null && baseKeyChar.isLetter()
      val hintBaseSize = when {
        isTopNumberRow -> 15f
        keySpec.secondaryHint.length > 1 -> 9.5f
        isSingleLetterHint && baseKeyChar in WIDE_LETTER_KEYS -> 11.0f
        isSingleLetterHint && baseKeyChar in NARROW_LETTER_KEYS -> 17.25f
        isSingleLetterHint -> 15.5f
        else -> 11.5f
      }
      Text(
        text = keySpec.secondaryHint,
        color = if (isFocused) accentColor else keyTextColor.copy(alpha = 0.78f),
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = (hintBaseSize * contentScale).sp,
        lineHeight = (hintBaseSize * 1.05f * contentScale).sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(
            top = if (isTopNumberRow || hintBaseSize >= 15f) 1.dp else 1.5.dp,
            end = (6f * contentScale).coerceAtLeast(4f).dp,
          ),
      )
    }

    // Center / Quarter-left key content (split difference between left and center when preview is present)
    val hasTopRightPreview = keySpec.secondaryHint != null
    val displayedCharacter = (keySpec.action as? KeyAction.Character)?.let { action ->
      when (shiftState) {
        ShiftState.OFF -> action.lower
        ShiftState.SHIFT, ShiftState.CAPS_LOCK -> action.upper
      }
    }
    val displayedChar = displayedCharacter?.firstOrNull()
    val isXHeightLower = displayedChar != null && displayedChar in X_HEIGHT_LOWER_CHARS
    val isShortAscenderOrDescender = displayedChar != null && displayedChar in SHORT_ASCENDER_OR_DESCENDER_CHARS

    Box(
      modifier = Modifier
        .matchParentSize()
        .padding(
          horizontal = if (hasTopRightPreview) (6f * contentScale).coerceAtLeast(4f).dp else 4.dp,
          vertical = if (hasTopRightPreview) 1.dp else 0.dp,
        ),
      contentAlignment = if (hasTopRightPreview) {
        val vBias = when {
          isXHeightLower -> 0.0f
          isShortAscenderOrDescender -> 0.14f
          else -> 0.2f
        }
        BiasAlignment(horizontalBias = -0.5f, verticalBias = vBias)
      } else {
        Alignment.Center
      },
    ) {
      when (val action = keySpec.action) {
        is KeyAction.Character -> {
          val display = displayedCharacter ?: action.lower
          val isNumberOrSymbol = displayedChar == null || !displayedChar.isLetter()
          val baseFontSize = when {
            isTopNumberRow -> 25.2f
            isNumberOrSymbol -> 26.4f
            isXHeightLower -> 32.0f
            isShortAscenderOrDescender -> 27.6f
            else -> 25.2f
          }
          val scaledFontSize = baseFontSize * contentScale
          Text(
            text = display,
            color = keyTextColor,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            fontSize = scaledFontSize.sp,
            lineHeight = scaledFontSize.sp,
            maxLines = 1,
          )
        }
        is KeyAction.SymbolPicker -> {
          Text(
            text = keySpec.primaryLabel,
            color = if (isFocused) accentColor else TextPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * 1.2f * contentScale).sp,
            maxLines = 1,
          )
        }
        KeyAction.VoiceInput -> {
          Icon(
            painter = painterResource(
              if (isVoiceListening) R.drawable.ic_graphic_eq else R.drawable.ic_mic
            ),
            contentDescription = stringResource(R.string.cd_voice_input),
            tint = when {
              isVoiceListening -> StatusWarning
              isFocused -> accentColor
              else -> TextPrimary
            },
            modifier = Modifier.size((20f * contentScale).dp),
          )
        }
        KeyAction.OpenSettings -> {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.cd_open_settings),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size((19f * contentScale).dp),
          )
        }
        KeyAction.CaseToggle -> {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              painter = painterResource(
                if (shiftState == ShiftState.CAPS_LOCK) {
                  R.drawable.ic_keyboard_capslock
                } else {
                  R.drawable.ic_arrow_upward
                }
              ),
              contentDescription = stringResource(R.string.cd_shift_key),
              tint = if (isShiftActive || isFocused) accentColor else TextPrimary,
              modifier = Modifier.size((18f * contentScale).dp),
            )
            if (shiftState != ShiftState.OFF) {
              Spacer(modifier = Modifier.height(1.dp))
              Box(
                modifier = Modifier
                  .size(width = (10f * contentScale).dp, height = 2.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
            }
          }
        }
        KeyAction.Backspace -> {
          Icon(
            painter = painterResource(R.drawable.ic_backspace),
            contentDescription = stringResource(R.string.cd_backspace_key),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size((18f * contentScale).dp),
          )
        }
        KeyAction.CursorLeft -> {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_cursor_left),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size((20f * contentScale).dp),
          )
        }
        KeyAction.CursorRight -> {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_cursor_right),
            tint = if (isFocused) accentColor else TextPrimary,
            modifier = Modifier.size((20f * contentScale).dp),
          )
        }
        KeyAction.Space -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((8f * contentScale).dp),
          ) {
            Box(
              modifier = Modifier
                .width((44f * contentScale).dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isFocused) accentColor else TextMuted.copy(alpha = 0.6f)),
            )
            Text(
              text = "SPACE",
              color = if (isFocused) TextPrimary else TextSecondary,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = (10f * contentScale).sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        KeyAction.PrimaryAction -> {
          val iconTint = if (isFocused) TextPrimary else accentColor
          val iconModifier = Modifier.size((16f * contentScale).dp)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * contentScale).dp),
          ) {
            when (imeActionLabel) {
              ImeActionLabel.SEARCH -> Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = imeActionLabel.label,
                tint = iconTint,
                modifier = iconModifier,
              )
              ImeActionLabel.GO, ImeActionLabel.NEXT -> Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = imeActionLabel.label,
                tint = iconTint,
                modifier = iconModifier,
              )
              ImeActionLabel.SEND -> Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = imeActionLabel.label,
                tint = iconTint,
                modifier = iconModifier,
              )
              ImeActionLabel.DONE -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = imeActionLabel.label,
                tint = iconTint,
                modifier = iconModifier,
              )
              ImeActionLabel.ENTER -> Icon(
                painter = painterResource(R.drawable.ic_keyboard_return),
                contentDescription = imeActionLabel.label,
                tint = iconTint,
                modifier = iconModifier,
              )
            }
            Text(
              text = imeActionLabel.label,
              color = TextPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = (13f * contentScale).sp,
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
  contentScale: Float,
  onSelect: (Int) -> Unit,
) {
  val cols = popup.columns.coerceAtLeast(1)
  val rows = popup.options.chunked(cols)

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color(0xF5151D2B),
    shadowElevation = 12.dp,
    border = androidx.compose.foundation.BorderStroke(
      width = 1.5.dp,
      color = if (popup.selectedIndex >= 0) accentColor else Color(0x66FFFFFF),
    ),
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
            val isMultiChar = symbol.length > 1
            Box(
              modifier = Modifier
                .widthIn(min = (38f * contentScale).dp)
                .height((38f * contentScale).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) focusedBg else ObsidianElevated)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) accentColor else KeyBorderSubtle,
                  shape = RoundedCornerShape(8.dp),
                )
                .clickable { onSelect(flatIndex) }
                .padding(horizontal = if (isMultiChar) (10f * contentScale).dp else 0.dp)
                .testTag("mini_popup_option_$flatIndex"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = symbol,
                color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.85f),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = ((if (isMultiChar) 14f else 18f) * contentScale).sp,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
