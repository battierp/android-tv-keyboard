package com.example

import com.example.data.GitHubUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun `compareVersions detects newer semantic versions`() {
    assertTrue(GitHubUpdater.compareVersions("1.0.3", "1.0.2") > 0)
    assertTrue(GitHubUpdater.compareVersions("1.1.0", "1.0.9") > 0)
    assertTrue(GitHubUpdater.compareVersions("2.0.0", "1.9.9") > 0)
    assertEquals(0, GitHubUpdater.compareVersions("1.0.2", "1.0.2"))
    assertTrue(GitHubUpdater.compareVersions("1.0.1", "1.0.2") < 0)
  }

  @Test
  fun `normalizeRepo strips github url prefix and trailing slashes`() {
    assertEquals(
      "myuser/android-tv-keyboard",
      GitHubUpdater.normalizeRepo("https://github.com/myuser/android-tv-keyboard/"),
    )
    assertEquals(
      "myuser/android-tv-keyboard",
      GitHubUpdater.normalizeRepo("  myuser/android-tv-keyboard  "),
    )
  }
}
