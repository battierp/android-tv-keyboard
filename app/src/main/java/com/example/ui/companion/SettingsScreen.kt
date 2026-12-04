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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.FocusAccent
import com.example.data.KeyDensity
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.data.UpdateCheckResult
import com.example.data.UpdateInstallState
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: KeyboardSettings,
  repoInput: String,
  updateCheckResult: UpdateCheckResult,
  updateInstallState: UpdateInstallState,
  onFocusAccentSelected: (FocusAccent) -> Unit,
  onOverlayOpacitySelected: (OverlayOpacity) -> Unit,
  onKeyDensitySelected: (KeyDensity) -> Unit,
  onShowSuggestionsChanged: (Boolean) -> Unit,
  onEnableQuickShortcutsChanged: (Boolean) -> Unit,
  onShowShortcutLegendChanged: (Boolean) -> Unit,
  onKeyClickSoundChanged: (Boolean) -> Unit,
  onRepoInputChanged: (String) -> Unit,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallClick: (String) -> Unit,
  onGrantInstallPermissionClick: () -> Unit,
  onRetryInstallClick: () -> Unit,
  onOpenUpdateBrowserClick: (String) -> Unit,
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

      // Appearance Customization Card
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

      // Built-in GitHub Releases In-App Updater Card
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
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = accentColor,
              )
              Column {
                Text(
                  text = stringResource(R.string.updater_card_title),
                  style = MaterialTheme.typography.titleLarge,
                  color = TextPrimary,
                )
                Text(
                  text = stringResource(R.string.updater_card_desc),
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
            Surface(
              shape = CircleShape,
              color = ObsidianElevated,
              border = BorderStroke(1.dp, ObsidianCardBorder),
            ) {
              Text(
                text = "v${BuildConfig.VERSION_NAME} (b${BuildConfig.VERSION_CODE})",
                color = accentColor,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }

          OutlinedTextField(
            value = repoInput,
            onValueChange = onRepoInputChanged,
            label = { Text(stringResource(R.string.updater_repo_label)) },
            placeholder = { Text(stringResource(R.string.updater_repo_placeholder)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = accentColor,
              unfocusedBorderColor = ObsidianCardBorder,
              focusedLabelColor = accentColor,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("github_repo_input"),
          )

          Button(
            onClick = onCheckForUpdatesClick,
            enabled = updateCheckResult !is UpdateCheckResult.Checking &&
              updateInstallState !is UpdateInstallState.Downloading,
            colors = ButtonDefaults.buttonColors(
              containerColor = accentColor,
              contentColor = ObsidianDeep,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("check_updates_button"),
          ) {
            if (updateCheckResult is UpdateCheckResult.Checking) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = ObsidianDeep,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Checking GitHub...", fontWeight = FontWeight.SemiBold)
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

          when (updateCheckResult) {
            UpdateCheckResult.Idle,
            UpdateCheckResult.Checking -> Unit
            is UpdateCheckResult.Error -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = updateCheckResult.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                )
              }
            }
            is UpdateCheckResult.Success -> {
              val release = updateCheckResult.release
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianElevated,
                border = BorderStroke(
                  width = 1.dp,
                  color = if (release.isNewerThanCurrent) accentColor else StatusSuccess.copy(alpha = 0.55f),
                ),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = if (release.isNewerThanCurrent) {
                        Icons.Rounded.SystemUpdate
                      } else {
                        Icons.Rounded.CheckCircle
                      },
                      contentDescription = null,
                      tint = if (release.isNewerThanCurrent) accentColor else StatusSuccess,
                    )
                    Text(
                      text = if (release.isNewerThanCurrent) {
                        "Update available: ${release.releaseName} (${release.tagName})"
                      } else {
                        "You're up to date (${release.tagName})"
                      },
                      style = MaterialTheme.typography.titleMedium,
                      color = TextPrimary,
                    )
                  }
                  if (release.releaseNotes.isNotBlank()) {
                    Text(
                      text = release.releaseNotes,
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextSecondary,
                    )
                  }

                  when (updateInstallState) {
                    is UpdateInstallState.Downloading -> {
                      val pct = updateInstallState.progress
                      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (pct != null) {
                          LinearProgressIndicator(
                            progress = { pct },
                            color = accentColor,
                            modifier = Modifier.fillMaxWidth(),
                          )
                          Text(
                            text = "Downloading APK (${(pct * 100).toInt()}%)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                          )
                        } else {
                          LinearProgressIndicator(
                            color = accentColor,
                            modifier = Modifier.fillMaxWidth(),
                          )
                          Text(
                            text = "Downloading APK...",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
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
                          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                              onClick = onGrantInstallPermissionClick,
                              colors = ButtonDefaults.buttonColors(
                                containerColor = StatusWarning,
                                contentColor = ObsidianDeep,
                              ),
                              modifier = Modifier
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
                            OutlinedButton(
                              onClick = onRetryInstallClick,
                              modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retry_install_button"),
                            ) {
                              Text("Install Now")
                            }
                          }
                        }
                      }
                    }
                    is UpdateInstallState.Error -> {
                      Text(
                        text = updateInstallState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusWarning,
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

                  Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (release.apkDownloadUrl != null) {
                      Button(
                        onClick = { onDownloadAndInstallClick(release.apkDownloadUrl) },
                        enabled = updateInstallState !is UpdateInstallState.Downloading,
                        colors = ButtonDefaults.buttonColors(
                          containerColor = accentColor,
                          contentColor = ObsidianDeep,
                        ),
                        modifier = Modifier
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
                          text = "${stringResource(R.string.updater_install_button)} (${release.tagName})",
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }

                    FilledTonalButton(
                      onClick = { onOpenUpdateBrowserClick(release.htmlUrl) },
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_update_browser_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(stringResource(R.string.updater_open_browser))
                    }
                  }

                  Text(
                    text = "Shared signing key ensures installing updates preserves your settings and keyboard activation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                  )
                }
              }
            }
          }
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
