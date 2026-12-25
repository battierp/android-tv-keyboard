package com.example.ui.companion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KeyDensity
import com.example.data.KeyTextColor
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
  val isFullyActivated = statusState.isImeEnabled && statusState.isImeDefault

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianDeep),
  ) {
    // Ambient cinema backdrop glow behind header and cards
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFF0A101C), ObsidianDeep, Color(0xFF090D16))
        )
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x2838BDF8), Color.Transparent),
          center = Offset(size.width * 0.14f, size.height * 0.08f),
          radius = size.width * 0.42f,
        ),
        center = Offset(size.width * 0.14f, size.height * 0.08f),
        radius = size.width * 0.42f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x1A6366F1), Color.Transparent),
          center = Offset(size.width * 0.88f, size.height * 0.85f),
          radius = size.width * 0.38f,
        ),
        center = Offset(size.width * 0.88f, size.height * 0.85f),
        radius = size.width * 0.38f,
      )
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 1280.dp)
        .align(Alignment.TopCenter)
        .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
      val isWideLayout = maxWidth >= 820.dp

      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        SettingsHeader(
          isEnabled = statusState.isImeEnabled,
          isDefault = statusState.isImeDefault,
        )

        if (statusState.hasHardwareKeyboard) {
          HardwareKeyboardBanner()
        }

        if (isWideLayout) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            // Left pinned column: live keyboard preview + test input
            Column(
              modifier = Modifier
                .weight(0.43f)
                .fillMaxHeight(),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              LiveKeyboardPreviewCard(settings = settings)
              SystemTestInputCard(
                systemTestText = statusState.systemTestText,
                onSystemTestTextChange = onSystemTestTextChange,
                onClearTestText = onClearTestText,
              )
            }

            // Right scrollable column: setup + appearance + compact bottom actions
            val rightScrollState = rememberScrollState()
            Column(
              modifier = Modifier
                .weight(0.57f)
                .fillMaxHeight()
                .verticalScroll(rightScrollState),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              AnimatedVisibility(visible = !isFullyActivated) {
                ActivationWizardCard(
                  statusState = statusState,
                  onEnableKeyboardClick = onEnableKeyboardClick,
                  onSelectKeyboardClick = onSelectKeyboardClick,
                  onRefreshStatusClick = onRefreshStatusClick,
                )
              }

              AppearanceCard(
                settings = settings,
                onKeyTextColorSelected = onKeyTextColorSelected,
                onOverlayOpacitySelected = onOverlayOpacitySelected,
                onKeyDensitySelected = onKeyDensitySelected,
                onShowSuggestionsChanged = onShowSuggestionsChanged,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                SwitchKeyboardCard(
                  onSelectKeyboardClick = onSelectKeyboardClick,
                  modifier = Modifier.weight(0.44f),
                )
                AppUpdatesCard(
                  statusState = statusState,
                  onCheckForUpdatesClick = onCheckForUpdatesClick,
                  onDownloadAndInstallClick = onDownloadAndInstallClick,
                  onGrantInstallPermissionClick = onGrantInstallPermissionClick,
                  onRetryInstallClick = onRetryInstallClick,
                  modifier = Modifier.weight(0.56f),
                )
              }

              Spacer(modifier = Modifier.height(6.dp))
            }
          }
        } else {
          // Graceful single-column layout for compact/portrait windows
          val scrollState = rememberScrollState()
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            LiveKeyboardPreviewCard(settings = settings)

            AnimatedVisibility(visible = !isFullyActivated) {
              ActivationWizardCard(
                statusState = statusState,
                onEnableKeyboardClick = onEnableKeyboardClick,
                onSelectKeyboardClick = onSelectKeyboardClick,
                onRefreshStatusClick = onRefreshStatusClick,
              )
            }

            SystemTestInputCard(
              systemTestText = statusState.systemTestText,
              onSystemTestTextChange = onSystemTestTextChange,
              onClearTestText = onClearTestText,
            )

            AppearanceCard(
              settings = settings,
              onKeyTextColorSelected = onKeyTextColorSelected,
              onOverlayOpacitySelected = onOverlayOpacitySelected,
              onKeyDensitySelected = onKeyDensitySelected,
              onShowSuggestionsChanged = onShowSuggestionsChanged,
            )

            SwitchKeyboardCard(
              onSelectKeyboardClick = onSelectKeyboardClick,
              modifier = Modifier.fillMaxWidth(),
            )

            AppUpdatesCard(
              statusState = statusState,
              onCheckForUpdatesClick = onCheckForUpdatesClick,
              onDownloadAndInstallClick = onDownloadAndInstallClick,
              onGrantInstallPermissionClick = onGrantInstallPermissionClick,
              onRetryInstallClick = onRetryInstallClick,
              modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsHeader(
  isEnabled: Boolean,
  isDefault: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.weight(1f),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Box(
          modifier = Modifier
            .size(54.dp)
            .background(
              Brush.radialGradient(
                colors = listOf(CyanElectric.copy(alpha = 0.42f), Color.Transparent)
              )
            ),
        )
        Image(
          painter = painterResource(id = R.drawable.img_lumina_logo_1796563192143),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        )
      }
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
    }
    StatusPill(isEnabled = isEnabled, isDefault = isDefault)
  }
}

@Composable
private fun HardwareKeyboardBanner() {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = StatusWarning.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_warning_amber),
        contentDescription = null,
        tint = StatusWarning,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = stringResource(R.string.hardware_keyboard_warning),
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
        fontSize = 13.sp,
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppearanceCard(
  settings: KeyboardSettings,
  onKeyTextColorSelected: (KeyTextColor) -> Unit,
  onOverlayOpacitySelected: (OverlayOpacity) -> Unit,
  onKeyDensitySelected: (KeyDensity) -> Unit,
  onShowSuggestionsChanged: (Boolean) -> Unit,
) {
  GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "APPEARANCE",
        style = MaterialTheme.typography.labelSmall,
        color = CyanSoft,
        letterSpacing = 1.6.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = settings.keyTextColor.label,
        style = MaterialTheme.typography.labelSmall,
        color = settings.keyTextColor.color,
        fontWeight = FontWeight.SemiBold,
      )
    }

    // All key letter color swatches scaled evenly onto a single line
    val colorRequesters = remember { List(KeyTextColor.entries.size) { FocusRequester() } }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      KeyTextColor.entries.forEachIndexed { index, colorOption ->
        ColorSwatchTile(
          option = colorOption,
          selected = settings.keyTextColor == colorOption,
          onClick = { onKeyTextColorSelected(colorOption) },
          modifier = Modifier
            .weight(1f)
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

    // Translucent backdrop opacity tiles
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = stringResource(R.string.settings_overlay_opacity),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        fontSize = 15.sp,
      )
      val opacityRequesters = remember { List(OverlayOpacity.entries.size) { FocusRequester() } }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OverlayOpacity.entries.forEachIndexed { index, opacity ->
          OpacityPreviewTile(
            option = opacity,
            selected = settings.overlayOpacity == opacity,
            onClick = { onOverlayOpacitySelected(opacity) },
            modifier = Modifier
              .weight(1f)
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

    // Proportional keyboard size segmented bar
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = stringResource(R.string.settings_key_density),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        fontSize = 15.sp,
      )
      val densityRequesters = remember { List(KeyDensity.entries.size) { FocusRequester() } }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KeyDensity.entries.forEachIndexed { index, density ->
          DensitySegmentTile(
            option = density,
            selected = settings.keyDensity == density,
            onClick = { onKeyDensitySelected(density) },
            modifier = Modifier
              .weight(1f)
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

    GlassToggleRow(
      title = stringResource(R.string.settings_suggestions_title),
      description = stringResource(R.string.settings_suggestions_desc),
      checked = settings.showSuggestions,
      onCheckedChange = onShowSuggestionsChanged,
      testTag = "toggle_suggestions",
    )
  }
}
