package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.companion.CompanionViewModel
import com.example.ui.companion.UnifiedSettingsScreen
import com.example.ui.theme.LuminaKeysTheme
import com.example.ui.theme.ObsidianDeep

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val requestMicPermission = intent?.getBooleanExtra(EXTRA_REQUEST_MIC_PERMISSION, false) == true
    val companionViewModel = ViewModelProvider(this)[CompanionViewModel::class.java]
    handleInstallStatusIntent(intent, companionViewModel)
    handleJustUpdatedIntent(intent)

    setContent {
      LuminaKeysTheme {
        LuminaCompanionApp(
          requestMicPermissionOnLaunch = requestMicPermission,
          onMicRequestCompleted = { finish() },
          viewModel = companionViewModel,
        )
      }
    }
    window.decorView.post {
      window.setBackgroundDrawableResource(R.color.obsidian_bg)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val companionViewModel = ViewModelProvider(this)[CompanionViewModel::class.java]
    handleInstallStatusIntent(intent, companionViewModel)
    handleJustUpdatedIntent(intent)
  }

  private fun handleJustUpdatedIntent(intent: Intent?) {
    if (intent?.getBooleanExtra(EXTRA_JUST_UPDATED, false) == true) {
      intent.removeExtra(EXTRA_JUST_UPDATED)
      Toast.makeText(
        this,
        "Updated Lumina Keys to v${BuildConfig.VERSION_NAME}",
        Toast.LENGTH_SHORT,
      ).show()
    }
  }

  private fun handleInstallStatusIntent(intent: Intent?, viewModel: CompanionViewModel) {
    if (intent?.action != ACTION_PACKAGE_INSTALL_STATUS) return
    intent.action = null
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
      @Suppress("DEPRECATION")
      intent.getParcelableExtra(Intent.EXTRA_INTENT)
    }
    val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
    viewModel.onPackageInstallStatus(
      status = status,
      confirmIntent = confirmIntent,
      statusMessage = statusMessage,
      launchConfirmActivity = { promptIntent ->
        promptIntent.flags = promptIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
        startActivity(promptIntent)
      },
    )
  }

  companion object {
    const val EXTRA_START_DESTINATION = "extra_start_destination"
    const val EXTRA_REQUEST_MIC_PERMISSION = "extra_request_mic_permission"
    const val EXTRA_JUST_UPDATED = "extra_just_updated"
    const val ROUTE_SETTINGS = "settings"
    const val ACTION_PACKAGE_INSTALL_STATUS = "com.example.ACTION_PACKAGE_INSTALL_STATUS"
  }
}

@Composable
fun LuminaCompanionApp(
  requestMicPermissionOnLaunch: Boolean = false,
  onMicRequestCompleted: () -> Unit = {},
  viewModel: CompanionViewModel = viewModel(),
) {
  val context = LocalContext.current
  val statusState by viewModel.statusState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    val msg = if (granted) {
      "Microphone enabled — tap the mic button on the keyboard to speak"
    } else {
      "Microphone permission is required for voice input"
    }
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    if (requestMicPermissionOnLaunch) {
      onMicRequestCompleted()
    }
  }

  LaunchedEffect(requestMicPermissionOnLaunch) {
    if (requestMicPermissionOnLaunch) {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAppResumed(context)
  }

  Scaffold(
    containerColor = ObsidianDeep,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      UnifiedSettingsScreen(
        statusState = statusState,
        settings = settings,
        onEnableKeyboardClick = { viewModel.openSystemKeyboardSettings(context) },
        onSelectKeyboardClick = { viewModel.showSystemKeyboardPicker() },
        onRefreshStatusClick = { viewModel.refreshSystemImeStatus() },
        onSystemTestTextChange = { viewModel.updateSystemTestText(it) },
        onClearTestText = { viewModel.clearSystemTestText() },
        onKeyTextColorSelected = { viewModel.setKeyTextColor(it) },
        onOverlayOpacitySelected = { viewModel.setOverlayOpacity(it) },
        onKeyDensitySelected = { viewModel.setKeyDensity(it) },
        onShowSuggestionsChanged = { viewModel.setShowSuggestions(it) },
        onCheckForUpdatesClick = { viewModel.checkForUpdates() },
        onDownloadAndInstallClick = { apkUrl, tagName ->
          viewModel.downloadAndInstallUpdate(context, apkUrl, tagName)
        },
        onGrantInstallPermissionClick = { viewModel.openInstallUnknownAppsSettings(context) },
        onRetryInstallClick = { viewModel.retryPendingInstall(context) },
      )
    }
  }
}
