package com.example

import android.content.Context
import android.content.Intent
import android.view.inputmethod.InputMethodManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Lumina Keys`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Lumina Keys", appName)
  }

  @Test
  fun `manifest registers TvKeyboardService as InputMethod`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager
    val resolved = pm.queryIntentServices(Intent("android.view.InputMethod"), 0)
    val hasService = resolved.any { it.serviceInfo.name.endsWith("TvKeyboardService") }
    assertTrue("TvKeyboardService must be declared with android.view.InputMethod intent", hasService)
  }

  @Test
  fun `InputMethodManager service is accessible`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    assertTrue(imm != null)
  }
}
