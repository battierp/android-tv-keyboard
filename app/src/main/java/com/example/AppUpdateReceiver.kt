package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.File

class AppUpdateReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

    val appContext = context.applicationContext
    val shouldAutoLaunch = consumePendingAutoLaunch(appContext)
    cleanupCachedUpdateApks(appContext)

    if (!shouldAutoLaunch) return

    val launchIntent = (
      appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        ?: Intent(appContext, MainActivity::class.java)
      ).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        putExtra(MainActivity.EXTRA_JUST_UPDATED, true)
      }

    runCatching {
      appContext.startActivity(launchIntent)
    }
  }

  companion object {
    private const val PREFS_NAME = "lumina_updater_prefs"
    private const val KEY_AUTO_LAUNCH_AFTER_UPDATE = "auto_launch_after_update"

    fun markPendingAutoLaunch(context: Context) {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_AUTO_LAUNCH_AFTER_UPDATE, true)
        .apply()
    }

    fun clearPendingAutoLaunch(context: Context) {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_AUTO_LAUNCH_AFTER_UPDATE)
        .apply()
    }

    internal fun consumePendingAutoLaunch(context: Context): Boolean {
      val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val pending = prefs.getBoolean(KEY_AUTO_LAUNCH_AFTER_UPDATE, false)
      if (pending) {
        prefs.edit().remove(KEY_AUTO_LAUNCH_AFTER_UPDATE).apply()
      }
      return pending
    }

    private fun cleanupCachedUpdateApks(context: Context) {
      runCatching {
        File(context.cacheDir, "updates").deleteRecursively()
      }
    }
  }
}
