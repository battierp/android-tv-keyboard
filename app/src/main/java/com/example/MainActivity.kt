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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.companion.CompanionViewModel
import com.example.ui.companion.UnifiedSettingsScreen
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminaKeysTheme
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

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

  var showLaunchSplash by remember(requestMicPermissionOnLaunch) {
    mutableStateOf(!requestMicPermissionOnLaunch)
  }

  LaunchedEffect(requestMicPermissionOnLaunch) {
    if (requestMicPermissionOnLaunch) {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    } else if (showLaunchSplash) {
      delay(950L)
      showLaunchSplash = false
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

      AnimatedVisibility(
        visible = showLaunchSplash,
        exit = fadeOut(animationSpec = tween(durationMillis = 280)),
        modifier = Modifier.fillMaxSize(),
      ) {
        LuminaSplashOverlay()
      }
    }
  }
}

@Composable
private fun LuminaSplashOverlay() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianDeep),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_lumina_logo_1796563192143),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .size(196.dp)
          .clip(RoundedCornerShape(28.dp)),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.app_name),
        color = TextPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        style = MaterialTheme.typography.displaySmall,
      )
      Spacer(modifier = Modifier.height(18.dp))
      Text(
        text = "LOADING",
        color = CyanElectric,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 5.sp,
      )
      Spacer(modifier = Modifier.height(10.dp))
      LinearProgressIndicator(
        color = CyanElectric,
        trackColor = ObsidianElevated,
        modifier = Modifier
          .width(156.dp)
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp)),
      )
    }
  }
}
