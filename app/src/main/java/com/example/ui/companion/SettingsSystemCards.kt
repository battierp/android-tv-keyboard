package com.example.ui.companion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.UpdateCheckResult
import com.example.data.UpdateInstallState
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassFocusBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ActivationWizardCard(
  statusState: CompanionStatusUiState,
  onEnableKeyboardClick: () -> Unit,
  onSelectKeyboardClick: () -> Unit,
  onRefreshStatusClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("google_tv_activation_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "GET STARTED",
          style = MaterialTheme.typography.labelSmall,
          color = CyanSoft,
          letterSpacing = 1.5.sp,
        )
        Text(
          text = stringResource(R.string.setup_card_title),
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      }
      TvFocusWrapper(shape = RoundedCornerShape(20.dp)) { focusModifier ->
        OutlinedButton(
          onClick = onRefreshStatusClick,
          modifier = focusModifier
            .focusProperties {
              left = FocusRequester.Cancel
              right = FocusRequester.Cancel
            }
            .minimumInteractiveComponentSize()
            .testTag("refresh_ime_status_button"),
          border = BorderStroke(1.dp, GlassBorder),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.btn_refresh_status), fontSize = 13.sp)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SetupStepItem(
        title = stringResource(R.string.setup_step_one_title),
        completed = statusState.isImeEnabled,
        statusText = if (statusState.isImeEnabled) {
          stringResource(R.string.status_enabled)
        } else {
          stringResource(R.string.status_not_enabled)
        },
        modifier = Modifier.weight(1f),
      )
      SetupStepItem(
        title = stringResource(R.string.setup_step_two_title),
        completed = statusState.isImeDefault,
        statusText = if (statusState.isImeDefault) {
          stringResource(R.string.status_active)
        } else {
          stringResource(R.string.status_inactive)
        },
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
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TvFocusWrapper(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.weight(1f),
      ) { focusModifier ->
        Button(
          onClick = onEnableKeyboardClick,
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanElectric,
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
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.btn_open_keyboard_settings),
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
          )
        }
      }

      TvFocusWrapper(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.weight(1f),
      ) { focusModifier ->
        FilledTonalButton(
          onClick = onSelectKeyboardClick,
          enabled = statusState.isImeEnabled,
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = GlassElevated,
            contentColor = TextPrimary,
          ),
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
            painter = painterResource(R.drawable.ic_keyboard),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.btn_choose_active_keyboard),
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun SetupStepItem(
  title: String,
  completed: Boolean,
  statusText: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color(0x661E293B),
    border = BorderStroke(
      width = 1.dp,
      color = if (completed) StatusSuccess.copy(alpha = 0.45f) else GlassBorder,
    ),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (completed) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = StatusSuccess,
          modifier = Modifier.size(18.dp),
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.ic_radio_button_unchecked),
          contentDescription = null,
          tint = CyanSoft,
          modifier = Modifier.size(18.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontSize = 13.sp,
          color = TextPrimary,
        )
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelSmall,
          color = if (completed) StatusSuccess else TextMuted,
        )
      }
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SystemTestInputCard(
  systemTestText: String,
  onSystemTestTextChange: (String) -> Unit,
  onClearTestText: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "TEST KEYBOARD",
        style = MaterialTheme.typography.labelSmall,
        color = CyanSoft,
        letterSpacing = 1.6.sp,
        fontWeight = FontWeight.SemiBold,
      )
      if (systemTestText.isNotEmpty()) {
        TvFocusWrapper(shape = RoundedCornerShape(16.dp)) { focusModifier ->
          OutlinedButton(
            onClick = onClearTestText,
            border = BorderStroke(1.dp, GlassBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            modifier = focusModifier
              .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
              }
              .minimumInteractiveComponentSize()
              .testTag("clear_test_field_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_delete_sweep),
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.playground_clear), fontSize = 12.sp)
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
                elevation = 10.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = CyanElectric,
                spotColor = CyanElectric,
              )
              .border(2.dp, GlassFocusBorder, RoundedCornerShape(12.dp))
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
        .padding(3.dp),
    ) {
      OutlinedTextField(
        value = systemTestText,
        onValueChange = onSystemTestTextChange,
        enabled = isEditingTestField,
        placeholder = { Text(stringResource(R.string.playground_system_field_placeholder), fontSize = 14.sp) },
        supportingText = {
          Text(
            text = if (isEditingTestField) {
              "Press Done or Back to exit."
            } else {
              "Press OK to try your live keyboard."
            },
            fontSize = 12.sp,
          )
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
          onDone = {
            keyboardController?.hide()
            returnFocusToBrowseBox = true
            isEditingTestField = false
          },
        ),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyanElectric,
          unfocusedBorderColor = GlassBorder,
          focusedLabelColor = CyanSoft,
          cursorColor = CyanElectric,
          focusedSupportingTextColor = CyanSoft,
          focusedContainerColor = Color(0x660F172A),
          unfocusedContainerColor = Color(0x550F172A),
          disabledContainerColor = Color(0x550F172A),
          disabledTextColor = TextPrimary,
          disabledBorderColor = if (isTestBoxFocused) GlassFocusBorder else GlassBorder,
          disabledPlaceholderColor = TextMuted,
          disabledSupportingTextColor = if (isTestBoxFocused) CyanSoft else TextMuted,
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

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SwitchKeyboardCard(
  onSelectKeyboardClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GlassCard(modifier = modifier, contentPadding = 16.dp) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_keyboard),
        contentDescription = null,
        tint = CyanElectric,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Switch Keyboard",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
    }
    Text(
      text = "Choose between Lumina Keys and other TV keyboards.",
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
      fontSize = 13.sp,
    )
    TvFocusWrapper(
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) { focusModifier ->
      FilledTonalButton(
        onClick = onSelectKeyboardClick,
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = GlassElevated,
          contentColor = TextPrimary,
        ),
        modifier = focusModifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("switch_keyboard_section_button"),
      ) {
        Text("Switch", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun AppUpdatesCard(
  statusState: CompanionStatusUiState,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallClick: (String, String) -> Unit,
  onGrantInstallPermissionClick: () -> Unit,
  onRetryInstallClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GlassCard(modifier = modifier, contentPadding = 16.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_system_update),
          contentDescription = null,
          tint = CyanElectric,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.updater_card_title),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
      }
      Text(
        text = "v${BuildConfig.VERSION_NAME}",
        style = MaterialTheme.typography.labelSmall,
        color = CyanSoft,
      )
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

    when (val result = statusState.updateCheckResult) {
      UpdateCheckResult.Idle -> {
        Text(
          text = stringResource(R.string.updater_card_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          fontSize = 13.sp,
        )
      }
      UpdateCheckResult.Checking -> {
        Text(
          text = "Checking GitHub Releases...",
          style = MaterialTheme.typography.bodyMedium,
          color = CyanSoft,
          fontSize = 13.sp,
        )
      }
      is UpdateCheckResult.Error -> {
        Text(
          text = result.message,
          style = MaterialTheme.typography.bodyMedium,
          color = StatusWarning,
          fontSize = 12.sp,
        )
      }
      is UpdateCheckResult.Success -> {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (result.release.isNewerThanCurrent) {
            Icon(
              painter = painterResource(R.drawable.ic_system_update),
              contentDescription = null,
              tint = CyanElectric,
              modifier = Modifier.size(16.dp),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = StatusSuccess,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = if (result.release.isNewerThanCurrent) {
              if (result.release.apkDownloadUrl != null) {
                "Update available (${result.release.tagName})"
              } else {
                "Update available (${result.release.tagName} · no APK)"
              }
            } else {
              "Up to date (${result.release.tagName})"
            },
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.sp,
            color = if (result.release.isNewerThanCurrent) CyanSoft else StatusSuccess,
          )
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TvFocusWrapper(shape = RoundedCornerShape(22.dp)) { focusModifier ->
        Button(
          onClick = {
            moveFocusToUpdateOnCheck = true
            onCheckForUpdatesClick()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (hasUpdateActionButton) GlassElevated else CyanElectric,
            contentColor = if (hasUpdateActionButton) TextPrimary else ObsidianDeep,
          ),
          modifier = focusModifier
            .focusRequester(checkUpdatesRequester)
            .focusProperties {
              right = if (hasUpdateActionButton) downloadUpdateRequester else FocusRequester.Cancel
            }
            .minimumInteractiveComponentSize()
            .testTag("check_updates_button"),
        ) {
          if (isChecking) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
              color = ObsidianDeep,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Checking...", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
          } else {
            Icon(
              painter = painterResource(R.drawable.ic_cloud_download),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.updater_check_button),
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
          }
        }
      }

      if (hasUpdateActionButton) {
        val actionUrl = release.apkDownloadUrl
        TvFocusWrapper(shape = RoundedCornerShape(22.dp)) { focusModifier ->
          Button(
            onClick = {
              if (!isBusy) {
                if (isDownloadedForRelease) {
                  onRetryInstallClick()
                } else {
                  onDownloadAndInstallClick(actionUrl, release.tagName)
                }
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = CyanElectric,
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
              painter = painterResource(R.drawable.ic_install_mobile),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = when {
                isDownloading -> "Downloading..."
                isPreparing -> "Opening..."
                isDownloadedForRelease -> "Install (${release.tagName})"
                else -> "Update (${release.tagName})"
              },
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
          }
        }
      }
    }

    when (val installState = statusState.updateInstallState) {
      is UpdateInstallState.Downloading -> {
        val pct = installState.progress
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (pct != null) {
            LinearProgressIndicator(progress = { pct }, color = CyanElectric, modifier = Modifier.fillMaxWidth())
            Text(text = "Downloading (${(pct * 100).toInt()}%)...", style = MaterialTheme.typography.labelSmall, color = CyanSoft)
          } else {
            LinearProgressIndicator(color = CyanElectric, modifier = Modifier.fillMaxWidth())
            Text(text = "Downloading APK...", style = MaterialTheme.typography.labelSmall, color = CyanSoft)
          }
        }
      }
      UpdateInstallState.NeedsInstallPermission -> {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = StatusWarning.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Allow \"Install unknown apps\" to install updates in-app.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
              fontSize = 12.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TvFocusWrapper(shape = RoundedCornerShape(20.dp)) { focusModifier ->
                Button(
                  onClick = onGrantInstallPermissionClick,
                  colors = ButtonDefaults.buttonColors(containerColor = StatusWarning, contentColor = ObsidianDeep),
                  modifier = focusModifier
                    .minimumInteractiveComponentSize()
                    .testTag("grant_install_permission_button"),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.ic_security),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("Allow", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
              }
              TvFocusWrapper(shape = RoundedCornerShape(20.dp)) { focusModifier ->
                OutlinedButton(
                  onClick = onRetryInstallClick,
                  border = BorderStroke(1.dp, GlassBorder),
                  modifier = focusModifier
                    .minimumInteractiveComponentSize()
                    .testTag("retry_install_button"),
                ) {
                  Text("Install", fontSize = 12.sp)
                }
              }
            }
          }
        }
      }
      is UpdateInstallState.Error -> {
        Text(text = installState.message, style = MaterialTheme.typography.bodyMedium, color = StatusWarning, fontSize = 12.sp)
      }
      UpdateInstallState.PreparingInstaller -> {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          LinearProgressIndicator(color = CyanElectric, modifier = Modifier.fillMaxWidth())
          Text(text = "Preparing installer...", style = MaterialTheme.typography.labelSmall, color = CyanSoft)
        }
      }
      UpdateInstallState.DownloadedReady -> {
        Text(
          text = "Downloaded — press Install above to upgrade.",
          style = MaterialTheme.typography.labelSmall,
          color = CyanSoft,
        )
      }
      UpdateInstallState.ReadyToInstall -> {
        Text(
          text = "Installer launched. Confirm to finish updating.",
          style = MaterialTheme.typography.labelSmall,
          color = StatusSuccess,
        )
      }
      UpdateInstallState.Idle -> Unit
    }
  }
}
