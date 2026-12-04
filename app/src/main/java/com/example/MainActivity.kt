package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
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

    setContent {
      LuminaKeysTheme {
        LuminaCompanionApp()
      }
    }
  }

  companion object {
    const val EXTRA_START_DESTINATION = "extra_start_destination"
    const val ROUTE_SETTINGS = "settings"
  }
}

@Composable
fun LuminaCompanionApp(
  viewModel: CompanionViewModel = viewModel(),
) {
  val context = LocalContext.current
  val statusState by viewModel.statusState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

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
        onFocusAccentSelected = { viewModel.setFocusAccent(it) },
        onOverlayOpacitySelected = { viewModel.setOverlayOpacity(it) },
        onKeyDensitySelected = { viewModel.setKeyDensity(it) },
        onShowSuggestionsChanged = { viewModel.setShowSuggestions(it) },
        onEnableQuickShortcutsChanged = { viewModel.setEnableQuickShortcuts(it) },
        onShowShortcutLegendChanged = { viewModel.setShowShortcutLegend(it) },
        onKeyClickSoundChanged = { viewModel.setKeyClickSound(it) },
        onCheckForUpdatesClick = { viewModel.checkForUpdates() },
        onDownloadAndInstallClick = { apkUrl -> viewModel.downloadAndInstallUpdate(context, apkUrl) },
        onGrantInstallPermissionClick = { viewModel.openInstallUnknownAppsSettings(context) },
        onRetryInstallClick = { viewModel.retryPendingInstall(context) },
        onOpenUpdateBrowserClick = { url -> viewModel.openUpdateUrl(context, url) },
      )
    }
  }
}
