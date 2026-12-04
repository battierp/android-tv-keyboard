package com.example.data

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class GitHubReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseName: String,
  val releaseNotes: String,
  val htmlUrl: String,
  val apkDownloadUrl: String?,
  val isNewerThanCurrent: Boolean,
)

sealed interface UpdateCheckResult {
  data object Idle : UpdateCheckResult
  data object Checking : UpdateCheckResult
  data class Success(val release: GitHubReleaseInfo) : UpdateCheckResult
  data class Error(val message: String) : UpdateCheckResult
}

sealed interface UpdateInstallState {
  data object Idle : UpdateInstallState
  data class Downloading(val progress: Float?) : UpdateInstallState
  data object PreparingInstaller : UpdateInstallState
  data object DownloadedReady : UpdateInstallState
  data object NeedsInstallPermission : UpdateInstallState
  data object ReadyToInstall : UpdateInstallState
  data class Error(val message: String) : UpdateInstallState
}

object GitHubUpdater {

  private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

  fun normalizeRepo(input: String): String {
    return input.trim()
      .removePrefix("https://github.com/")
      .removePrefix("http://github.com/")
      .trim('/')
  }

  suspend fun checkLatestRelease(
    repoInput: String,
    currentVersionName: String,
  ): UpdateCheckResult = withContext(Dispatchers.IO) {
    val repo = normalizeRepo(repoInput)
    if (!REPO_PATTERN.matches(repo)) {
      return@withContext UpdateCheckResult.Error(
        "Enter a valid GitHub repository in owner/repo format (e.g. yourname/android-tv-keyboard)."
      )
    }

    val endpoint = "https://api.github.com/repos/$repo/releases/latest"
    var connection: HttpURLConnection? = null
    try {
      connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 10_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "LuminaKeysTV/$currentVersionName")
      }

      val statusCode = connection.responseCode
      if (statusCode == 404) {
        return@withContext UpdateCheckResult.Error(
          "No published releases found for $repo. Make sure the repository is public and has a release."
        )
      }
      if (statusCode !in 200..299) {
        return@withContext UpdateCheckResult.Error("GitHub returned HTTP $statusCode.")
      }

      val payload = connection.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(payload)
      val tagName = json.optString("tag_name", "").ifBlank { json.optString("name", "") }
      val releaseName = json.optString("name", tagName)
      val releaseNotes = json.optString("body", "").trim()
      val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")

      var apkUrl: String? = null
      val assets = json.optJSONArray("assets")
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name", "")
          if (name.endsWith(".apk", ignoreCase = true)) {
            apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
            break
          }
        }
      }

      val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
      val isNewer = compareVersions(remoteVersion, currentVersionName) > 0

      UpdateCheckResult.Success(
        GitHubReleaseInfo(
          tagName = tagName.ifBlank { "latest" },
          versionName = remoteVersion.ifBlank { tagName },
          releaseName = releaseName,
          releaseNotes = releaseNotes,
          htmlUrl = htmlUrl,
          apkDownloadUrl = apkUrl,
          isNewerThanCurrent = isNewer,
        )
      )
    } catch (e: Exception) {
      UpdateCheckResult.Error("Could not reach GitHub: ${e.localizedMessage ?: "network error"}")
    } finally {
      connection?.disconnect()
    }
  }

  suspend fun downloadApk(
    context: Context,
    downloadUrl: String,
    userAgent: String,
    onProgress: (Float?) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val targetFile = File(updatesDir, "lumina-keys-update.apk")
    val tempFile = File(updatesDir, "lumina-keys-update.apk.tmp")

    var currentUrl = downloadUrl
    var connection: HttpURLConnection? = null
    try {
      for (hop in 0..5) {
        connection?.disconnect()
        connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          instanceFollowRedirects = false
          connectTimeout = 15_000
          readTimeout = 30_000
          setRequestProperty("User-Agent", userAgent)
          setRequestProperty("Accept", "application/octet-stream")
        }
        val code = connection.responseCode
        if (code in listOf(301, 302, 303, 307, 308)) {
          val location = connection.getHeaderField("Location")
            ?: return@withContext Result.failure(IllegalStateException("Redirect missing Location"))
          currentUrl = URL(URL(currentUrl), location).toString()
          continue
        }
        if (code !in 200..299) {
          return@withContext Result.failure(IllegalStateException("Download failed (HTTP $code)"))
        }
        break
      }

      val activeConn = connection
        ?: return@withContext Result.failure(IllegalStateException("Connection failed"))
      val totalBytes = activeConn.contentLengthLong
      onProgress(if (totalBytes > 0) 0f else null)

      activeConn.inputStream.use { input ->
        FileOutputStream(tempFile).use { output ->
          val buffer = ByteArray(16 * 1024)
          var downloaded = 0L
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            downloaded += read
            if (totalBytes > 0) {
              onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }
          }
          output.flush()
        }
      }

      // Verify ZIP/APK header magic bytes ('P', 'K', 3, 4)
      val header = ByteArray(4)
      tempFile.inputStream().use { it.read(header) }
      if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
        tempFile.delete()
        return@withContext Result.failure(IllegalStateException("Downloaded file is not a valid APK"))
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }
      Result.success(targetFile)
    } catch (e: Exception) {
      tempFile.delete()
      Result.failure(e)
    } finally {
      connection?.disconnect()
    }
  }

  fun compareVersions(remote: String, current: String): Int {
    val remoteParts = remote.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
    val currentParts = current.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
    if (remoteParts.isEmpty() || currentParts.isEmpty()) {
      return if (remote.isNotBlank() && remote != current) 1 else 0
    }
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val c = currentParts.getOrElse(i) { 0 }
      if (r != c) return r.compareTo(c)
    }
    return 0
  }
}
