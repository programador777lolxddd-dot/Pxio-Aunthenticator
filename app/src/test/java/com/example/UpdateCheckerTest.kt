package com.example

import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

  @Test
  fun semanticVersionComparisonDetectsNewerRelease() {
    assertTrue(UpdateChecker.isRemoteVersionNewer("v1.1", "1.0"))
    assertTrue(UpdateChecker.isRemoteVersionNewer("1.0.1", "1.0"))
    assertTrue(UpdateChecker.isRemoteVersionNewer("v1.10", "1.2"))
    assertFalse(UpdateChecker.isRemoteVersionNewer("v1.0", "1.0"))
    assertFalse(UpdateChecker.isRemoteVersionNewer("0.9", "1.0"))
  }

  @Test
  fun parseReleaseSelectsApkBrowserDownloadUrl() {
    val payload = """
      {
        "tag_name": "v1.1",
        "name": "Pxio Auntenticator v1.1",
        "body": "Mejoras de rendimiento",
        "html_url": "https://github.com/programador777lolxddd-dot/Pxio-Aunthenticator/releases/tag/v1.1",
        "assets": [
          {
            "name": "pxio-v1.1.apk",
            "browser_download_url": "https://github.com/programador777lolxddd-dot/Pxio-Aunthenticator/releases/download/v1.1/pxio-v1.1.apk"
          }
        ]
      }
    """.trimIndent()

    val result = UpdateChecker.parseReleaseResponse(payload, "1.0")
    assertTrue(result is UpdateCheckResult.UpdateAvailable)
    val update = (result as UpdateCheckResult.UpdateAvailable).update
    assertEquals("v1.1", update.versionTag)
    assertEquals(
      "https://github.com/programador777lolxddd-dot/Pxio-Aunthenticator/releases/download/v1.1/pxio-v1.1.apk",
      update.actionUrl,
    )
  }
}
