package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.companion.CompanionViewModel
import com.example.ui.companion.SettingsScreen
import com.example.ui.companion.SetupAndTestScreen
import com.example.ui.theme.LuminaKeysTheme
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val startRoute = intent?.getStringExtra(EXTRA_START_DESTINATION) ?: ROUTE_SETUP_PLAYGROUND

    setContent {
      LuminaKeysTheme {
        LuminaCompanionApp(startRoute = startRoute)
      }
    }
  }

  companion object {
    const val EXTRA_START_DESTINATION = "extra_start_destination"
    const val ROUTE_SETUP_PLAYGROUND = "setup_playground"
    const val ROUTE_SETTINGS = "settings"
  }
}

@Composable
fun LuminaCompanionApp(
  startRoute: String = MainActivity.ROUTE_SETUP_PLAYGROUND,
  viewModel: CompanionViewModel = viewModel(),
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: startRoute

  val statusState by viewModel.statusState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAppResumed(context)
  }

  val navItems = listOf(
    Triple(MainActivity.ROUTE_SETUP_PLAYGROUND, stringResource(R.string.nav_home), Icons.Rounded.Keyboard),
    Triple(MainActivity.ROUTE_SETTINGS, stringResource(R.string.nav_settings), Icons.Rounded.Tune),
  )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = ObsidianDeep,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = ObsidianSurface) {
            navItems.forEach { (route, label, icon) ->
              val selected = currentRoute == route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(route) {
                    popUpTo(MainActivity.ROUTE_SETUP_PLAYGROUND) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) settings.focusAccent.color else TextSecondary,
                  )
                },
                label = {
                  Text(
                    text = label,
                    color = if (selected) TextPrimary else TextSecondary,
                  )
                },
                modifier = Modifier.testTag("nav_bar_$route"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(containerColor = ObsidianSurface) {
            navItems.forEach { (route, label, icon) ->
              val selected = currentRoute == route
              NavigationRailItem(
                selected = selected,
                onClick = {
                  navController.navigate(route) {
                    popUpTo(MainActivity.ROUTE_SETUP_PLAYGROUND) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) settings.focusAccent.color else TextSecondary,
                  )
                },
                label = {
                  Text(
                    text = label,
                    color = if (selected) TextPrimary else TextSecondary,
                  )
                },
                modifier = Modifier.testTag("nav_rail_$route"),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = if (startRoute == MainActivity.ROUTE_SETTINGS) {
            MainActivity.ROUTE_SETTINGS
          } else {
            MainActivity.ROUTE_SETUP_PLAYGROUND
          },
          modifier = Modifier.weight(1f),
        ) {
          composable(MainActivity.ROUTE_SETUP_PLAYGROUND) {
            SetupAndTestScreen(
              statusState = statusState,
              settings = settings,
              onEnableKeyboardClick = { viewModel.openSystemKeyboardSettings(context) },
              onSelectKeyboardClick = { viewModel.showSystemKeyboardPicker() },
              onRefreshStatusClick = { viewModel.refreshSystemImeStatus() },
              onSystemTestTextChange = { viewModel.updateSystemTestText(it) },
              onClearTestText = { viewModel.clearSystemTestText() },
            )
          }
          composable(MainActivity.ROUTE_SETTINGS) {
            SettingsScreen(
              settings = settings,
              repoInput = statusState.repoInput,
              updateCheckResult = statusState.updateCheckResult,
              updateInstallState = statusState.updateInstallState,
              onFocusAccentSelected = { viewModel.setFocusAccent(it) },
              onOverlayOpacitySelected = { viewModel.setOverlayOpacity(it) },
              onKeyDensitySelected = { viewModel.setKeyDensity(it) },
              onShowSuggestionsChanged = { viewModel.setShowSuggestions(it) },
              onEnableQuickShortcutsChanged = { viewModel.setEnableQuickShortcuts(it) },
              onShowShortcutLegendChanged = { viewModel.setShowShortcutLegend(it) },
              onKeyClickSoundChanged = { viewModel.setKeyClickSound(it) },
              onRepoInputChanged = { viewModel.updateRepoInput(it) },
              onCheckForUpdatesClick = { viewModel.checkForUpdates() },
              onDownloadAndInstallClick = { apkUrl -> viewModel.downloadAndInstallUpdate(context, apkUrl) },
              onGrantInstallPermissionClick = { viewModel.openInstallUnknownAppsSettings(context) },
              onRetryInstallClick = { viewModel.retryPendingInstall(context) },
              onOpenUpdateBrowserClick = { url -> viewModel.openUpdateUrl(context, url) },
            )
          }
        }
      }
    }
  }
}
