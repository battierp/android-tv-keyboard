package com.example.ui.companion

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppUpdateReceiver
import com.example.BuildConfig
import com.example.MainActivity
import com.example.data.GitHubUpdater
import com.example.data.KeyDensity
import com.example.data.KeyTextColor
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.data.UpdateCheckResult
import com.example.data.UpdateInstallState
import com.example.ime.TvKeyboardService
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CompanionStatusUiState(
  val isImeEnabled: Boolean = false,
  val isImeDefault: Boolean = false,
  val hasHardwareKeyboard: Boolean = false,
  val settingsFallbackNotice: Boolean = false,
  val systemTestText: String = "",
  val updateCheckResult: UpdateCheckResult = UpdateCheckResult.Idle,
  val updateInstallState: UpdateInstallState = UpdateInstallState.Idle,
  val downloadedApkTag: String? = null,
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = KeyboardPreferencesRepository(application.applicationContext)
  private val imm = application.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
  private var pendingApkFile: File? = null

  val settings: StateFlow<KeyboardSettings> = repository.settingsFlow
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = KeyboardSettings(),
    )

  private val _statusState = MutableStateFlow(CompanionStatusUiState())
  val statusState: StateFlow<CompanionStatusUiState> = _statusState.asStateFlow()

  init {
    refreshSystemImeStatus()
    if (BuildConfig.GITHUB_REPO.isNotBlank()) {
      checkForUpdates()
    }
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

  fun checkForUpdates() {
    val installState = _statusState.value.updateInstallState
    if (_statusState.value.updateCheckResult is UpdateCheckResult.Checking ||
      installState is UpdateInstallState.Downloading ||
      installState is UpdateInstallState.PreparingInstaller
    ) {
      return
    }
    val repo = BuildConfig.GITHUB_REPO
    if (repo.isBlank()) {
      _statusState.update {
        it.copy(
          updateCheckResult = UpdateCheckResult.Error(
            "Install a GitHub Release APK to enable automatic repository update checks."
          )
        )
      }
      return
    }

    _statusState.update {
      it.copy(
        updateCheckResult = UpdateCheckResult.Checking,
        updateInstallState = UpdateInstallState.Idle,
      )
    }
    viewModelScope.launch {
      val result = GitHubUpdater.checkLatestRelease(
        repoInput = repo,
        currentVersionName = BuildConfig.VERSION_NAME,
      )
      _statusState.update { current ->
        val newReleaseTag = (result as? UpdateCheckResult.Success)?.release?.tagName
        val keepDownloaded = newReleaseTag != null &&
          newReleaseTag == current.downloadedApkTag &&
          pendingApkFile?.exists() == true
        if (!keepDownloaded) {
          pendingApkFile = null
        }
        current.copy(
          updateCheckResult = result,
          downloadedApkTag = if (keepDownloaded) current.downloadedApkTag else null,
        )
      }
    }
  }

  fun downloadAndInstallUpdate(context: Context, apkUrl: String, tagName: String) {
    val currentInstallState = _statusState.value.updateInstallState
    if (currentInstallState is UpdateInstallState.Downloading ||
      currentInstallState is UpdateInstallState.PreparingInstaller
    ) {
      return
    }

    val existingApk = pendingApkFile
    if (_statusState.value.downloadedApkTag == tagName && existingApk != null && existingApk.exists()) {
      installDownloadedApk(context, existingApk)
      return
    }

    _statusState.update {
      it.copy(
        updateInstallState = UpdateInstallState.Downloading(0f),
        downloadedApkTag = null,
      )
    }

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
          _statusState.update { it.copy(downloadedApkTag = tagName) }
          installDownloadedApk(context, apkFile)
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
    val installState = _statusState.value.updateInstallState
    if (installState is UpdateInstallState.Downloading ||
      installState is UpdateInstallState.PreparingInstaller
    ) {
      return
    }
    val apk = pendingApkFile
    if (apk != null && apk.exists()) {
      installDownloadedApk(context, apk)
    } else {
      val release = (_statusState.value.updateCheckResult as? UpdateCheckResult.Success)?.release
      if (release?.apkDownloadUrl != null) {
        downloadAndInstallUpdate(context, release.apkDownloadUrl, release.tagName)
      }
    }
  }

  fun onPackageInstallStatus(
    status: Int,
    confirmIntent: Intent?,
    statusMessage: String?,
    launchConfirmActivity: (Intent) -> Unit,
  ) {
    when (status) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        if (confirmIntent != null) {
          try {
            launchConfirmActivity(confirmIntent)
            _statusState.update { it.copy(updateInstallState = UpdateInstallState.ReadyToInstall) }
          } catch (e: Exception) {
            val apk = pendingApkFile
            if (apk != null && apk.exists()) {
              fallbackViewInstaller(getApplication(), apk)
            } else {
              _statusState.update {
                it.copy(
                  updateInstallState = UpdateInstallState.Error(
                    "Unable to open installer: ${e.localizedMessage ?: "error"}"
                  )
                )
              }
            }
          }
        } else {
          val apk = pendingApkFile
          if (apk != null && apk.exists()) {
            fallbackViewInstaller(getApplication(), apk)
          }
        }
      }
      PackageInstaller.STATUS_SUCCESS -> {
        _statusState.update { it.copy(updateInstallState = UpdateInstallState.ReadyToInstall) }
      }
      PackageInstaller.STATUS_FAILURE_ABORTED -> {
        AppUpdateReceiver.clearPendingAutoLaunch(getApplication())
        _statusState.update { it.copy(updateInstallState = UpdateInstallState.DownloadedReady) }
      }
      else -> {
        AppUpdateReceiver.clearPendingAutoLaunch(getApplication())
        val message = statusMessage?.takeIf { it.isNotBlank() }
          ?: "Package installation failed (code $status)."
        _statusState.update { it.copy(updateInstallState = UpdateInstallState.Error(message)) }
      }
    }
  }

  private fun installDownloadedApk(context: Context, apkFile: File) {
    if (canInstallUnknownApps(context)) {
      launchApkInstaller(context, apkFile)
    } else {
      _statusState.update {
        it.copy(updateInstallState = UpdateInstallState.NeedsInstallPermission)
      }
    }
  }

  private fun canInstallUnknownApps(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  private fun launchApkInstaller(context: Context, apkFile: File) {
    val appContext = context.applicationContext
    AppUpdateReceiver.markPendingAutoLaunch(appContext)
    showAutoRelaunchToast(appContext)
    _statusState.update { it.copy(updateInstallState = UpdateInstallState.PreparingInstaller) }
    viewModelScope.launch {
      try {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
          val packageInstaller = appContext.packageManager.packageInstaller
          packageInstaller.mySessions.forEach { info ->
            runCatching { packageInstaller.abandonSession(info.sessionId) }
          }
          val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
          ).apply {
            setAppPackageName(appContext.packageName)
            setSize(apkFile.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              setInstallReason(PackageManager.INSTALL_REASON_USER)
            }
          }
          val sessionId = packageInstaller.createSession(params)
          packageInstaller.openSession(sessionId).use { session ->
            session.openWrite("lumina-keys-update.apk", 0, apkFile.length()).use { out ->
              apkFile.inputStream().use { input ->
                input.copyTo(out)
              }
              session.fsync(out)
            }
            val callbackIntent = Intent(appContext, MainActivity::class.java).apply {
              action = MainActivity.ACTION_PACKAGE_INSTALL_STATUS
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
              PendingIntent.FLAG_UPDATE_CURRENT
            }
            val statusSender = PendingIntent.getActivity(
              appContext,
              sessionId,
              callbackIntent,
              pendingFlags,
            )
            session.commit(statusSender.intentSender)
          }
        }
      } catch (_: Exception) {
        fallbackViewInstaller(context, apkFile, showToast = false)
      }
    }
  }

  private fun fallbackViewInstaller(
    context: Context,
    apkFile: File,
    showToast: Boolean = true,
  ) {
    val appContext = context.applicationContext
    AppUpdateReceiver.markPendingAutoLaunch(appContext)
    if (showToast) {
      showAutoRelaunchToast(appContext)
    }
    try {
      val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile,
      )
      val activity = findActivity(context)
      val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (activity == null) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
      (activity ?: context).startActivity(installIntent)
      _statusState.update { it.copy(updateInstallState = UpdateInstallState.ReadyToInstall) }
    } catch (e: Exception) {
      AppUpdateReceiver.clearPendingAutoLaunch(appContext)
      _statusState.update {
        it.copy(
          updateInstallState = UpdateInstallState.Error(
            "Unable to launch package installer: ${e.localizedMessage ?: "error"}"
          )
        )
      }
    }
  }

  private fun showAutoRelaunchToast(context: Context) {
    Toast.makeText(
      context.applicationContext,
      "Lumina Keys will relaunch automatically in a few seconds after installing",
      Toast.LENGTH_LONG,
    ).show()
  }

  private tailrec fun findActivity(context: Context): Activity? {
    return when (context) {
      is Activity -> context
      is ContextWrapper -> findActivity(context.baseContext)
      else -> null
    }
  }

  fun setKeyTextColor(color: KeyTextColor) {
    viewModelScope.launch { repository.setKeyTextColor(color) }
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
}
