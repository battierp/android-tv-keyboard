package com.example.ui.companion

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.FocusAccent
import com.example.data.GitHubUpdater
import com.example.data.KeyDensity
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.data.UpdateCheckResult
import com.example.data.UpdateInstallState
import com.example.ime.TvKeyboardService
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanionStatusUiState(
  val isImeEnabled: Boolean = false,
  val isImeDefault: Boolean = false,
  val hasHardwareKeyboard: Boolean = false,
  val settingsFallbackNotice: Boolean = false,
  val systemTestText: String = "",
  val repoInput: String = "",
  val updateCheckResult: UpdateCheckResult = UpdateCheckResult.Idle,
  val updateInstallState: UpdateInstallState = UpdateInstallState.Idle,
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = KeyboardPreferencesRepository(application.applicationContext)
  private val imm = application.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
  private var hasInitializedRepoInput = false
  private var pendingApkFile: File? = null

  val settings: StateFlow<KeyboardSettings> = repository.settingsFlow
    .onEach { loaded ->
      if (!hasInitializedRepoInput && loaded.githubRepo.isNotBlank()) {
        hasInitializedRepoInput = true
        _statusState.update { it.copy(repoInput = loaded.githubRepo) }
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = KeyboardSettings(),
    )

  private val _statusState = MutableStateFlow(CompanionStatusUiState())
  val statusState: StateFlow<CompanionStatusUiState> = _statusState.asStateFlow()

  init {
    refreshSystemImeStatus()
  }

  fun refreshSystemImeStatus() {
    val context = getApplication<Application>()
    val myComponent = ComponentName(context, TvKeyboardService::class.java)
    val myShortId = myComponent.flattenToShortString()
    val myFullId = myComponent.flattenToString()

    val enabledList = imm?.enabledInputMethodList.orEmpty()
    val isEnabled = enabledList.any { info ->
      info.id == myShortId || info.id == myFullId || info.component == myComponent
    }

    val defaultIme = runCatching {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    }.getOrNull()
    val isDefault = defaultIme == myShortId || defaultIme == myFullId

    val config = context.resources.configuration
    val hasPhysicalKeyboard = config.keyboard != Configuration.KEYBOARD_NOKEYS &&
      config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO

    _statusState.update {
      it.copy(
        isImeEnabled = isEnabled,
        isImeDefault = isDefault,
        hasHardwareKeyboard = hasPhysicalKeyboard,
      )
    }
  }

  fun onAppResumed(context: Context) {
    refreshSystemImeStatus()
    val apk = pendingApkFile
    if (
      apk != null &&
      apk.exists() &&
      _statusState.value.updateInstallState == UpdateInstallState.NeedsInstallPermission &&
      canInstallUnknownApps(context)
    ) {
      launchApkInstaller(context, apk)
    }
  }

  fun openSystemKeyboardSettings(context: Context) {
    val imeIntent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(imeIntent)
      _statusState.update { it.copy(settingsFallbackNotice = false) }
    } catch (_: ActivityNotFoundException) {
      val fallback = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(fallback) }
      _statusState.update { it.copy(settingsFallbackNotice = true) }
    }
  }

  fun showSystemKeyboardPicker() {
    imm?.showInputMethodPicker()
  }

  fun updateSystemTestText(value: String) {
    _statusState.update { it.copy(systemTestText = value) }
  }

  fun clearSystemTestText() {
    _statusState.update { it.copy(systemTestText = "") }
  }

  fun updateRepoInput(value: String) {
    hasInitializedRepoInput = true
    _statusState.update { it.copy(repoInput = value) }
  }

  fun checkForUpdates() {
    val normalized = GitHubUpdater.normalizeRepo(_statusState.value.repoInput)
    _statusState.update {
      it.copy(
        repoInput = normalized,
        updateCheckResult = UpdateCheckResult.Checking,
        updateInstallState = UpdateInstallState.Idle,
      )
    }
    viewModelScope.launch {
      if (normalized.isNotBlank()) {
        repository.setGithubRepo(normalized)
      }
      val result = GitHubUpdater.checkLatestRelease(
        repoInput = normalized,
        currentVersionName = BuildConfig.VERSION_NAME,
      )
      _statusState.update { it.copy(updateCheckResult = result) }
    }
  }

  fun downloadAndInstallUpdate(context: Context, apkUrl: String) {
    if (_statusState.value.updateInstallState is UpdateInstallState.Downloading) return
    _statusState.update { it.copy(updateInstallState = UpdateInstallState.Downloading(0f)) }

    viewModelScope.launch {
      val result = GitHubUpdater.downloadApk(
        context = context.applicationContext,
        downloadUrl = apkUrl,
        userAgent = "LuminaKeysTV/${BuildConfig.VERSION_NAME}",
        onProgress = { progress ->
          _statusState.update {
            it.copy(updateInstallState = UpdateInstallState.Downloading(progress))
          }
        },
      )
      result.fold(
        onSuccess = { apkFile ->
          pendingApkFile = apkFile
          if (canInstallUnknownApps(context)) {
            launchApkInstaller(context, apkFile)
          } else {
            _statusState.update {
              it.copy(updateInstallState = UpdateInstallState.NeedsInstallPermission)
            }
          }
        },
        onFailure = { error ->
          _statusState.update {
            it.copy(
              updateInstallState = UpdateInstallState.Error(
                error.localizedMessage ?: "Failed to download APK."
              )
            )
          }
        },
      )
    }
  }

  fun openInstallUnknownAppsSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(intent)
        return
      } catch (_: ActivityNotFoundException) {
        // Fallback below for OEM TV boxes
      }
    }
    val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(fallback) }
  }

  fun retryPendingInstall(context: Context) {
    val apk = pendingApkFile ?: return
    if (!apk.exists()) return
    if (canInstallUnknownApps(context)) {
      launchApkInstaller(context, apk)
    } else {
      openInstallUnknownAppsSettings(context)
    }
  }

  fun openUpdateUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  private fun canInstallUnknownApps(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  private fun launchApkInstaller(context: Context, apkFile: File) {
    try {
      val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile,
      )
      val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(installIntent)
      _statusState.update { it.copy(updateInstallState = UpdateInstallState.ReadyToInstall) }
    } catch (e: Exception) {
      _statusState.update {
        it.copy(
          updateInstallState = UpdateInstallState.Error(
            "Unable to launch package installer: ${e.localizedMessage ?: "error"}"
          )
        )
      }
    }
  }

  fun setFocusAccent(accent: FocusAccent) {
    viewModelScope.launch { repository.setFocusAccent(accent) }
  }

  fun setOverlayOpacity(opacity: OverlayOpacity) {
    viewModelScope.launch { repository.setOverlayOpacity(opacity) }
  }

  fun setKeyDensity(density: KeyDensity) {
    viewModelScope.launch { repository.setKeyDensity(density) }
  }

  fun setShowSuggestions(enabled: Boolean) {
    viewModelScope.launch { repository.setShowSuggestions(enabled) }
  }

  fun setEnableQuickShortcuts(enabled: Boolean) {
    viewModelScope.launch { repository.setEnableQuickShortcuts(enabled) }
  }

  fun setShowShortcutLegend(enabled: Boolean) {
    viewModelScope.launch { repository.setShowShortcutLegend(enabled) }
  }

  fun setKeyClickSound(enabled: Boolean) {
    viewModelScope.launch { repository.setKeyClickSound(enabled) }
  }
}
