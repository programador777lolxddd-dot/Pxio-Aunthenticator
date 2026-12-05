package com.example.update

import top.pxio.authenticator.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubAsset(
  val name: String = "",
  @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

@Serializable
data class GitHubRelease(
  @SerialName("tag_name") val tagName: String = "",
  val name: String = "",
  val body: String = "",
  @SerialName("html_url") val htmlUrl: String = "",
  val assets: List<GitHubAsset> = emptyList(),
)

data class AvailableUpdate(
  val versionTag: String,
  val releaseTitle: String,
  val notes: String,
  val actionUrl: String,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val update: AvailableUpdate) : UpdateCheckResult
  data object UpToDate : UpdateCheckResult
  data object OfflineOrUnavailable : UpdateCheckResult
}

object UpdateChecker {
  private const val LATEST_RELEASE_ENDPOINT =
    "https://api.github.com/repos/programador777lolxddd-dot/Pxio-Aunthenticator/releases/latest"

  private val json = Json { ignoreUnknownKeys = true }

  suspend fun checkLatestRelease(
    currentVersion: String = BuildConfig.VERSION_NAME,
  ): UpdateCheckResult = withContext(Dispatchers.IO) {
    runCatching {
      val connection = (URL(LATEST_RELEASE_ENDPOINT).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5_000
        readTimeout = 5_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Pxio-Auntenticator-Android/$currentVersion")
      }

      try {
        if (connection.responseCode !in 200..299) {
          return@withContext UpdateCheckResult.OfflineOrUnavailable
        }
        val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
        parseReleaseResponse(bodyText, currentVersion)
      } finally {
        connection.disconnect()
      }
    }.getOrElse {
      UpdateCheckResult.OfflineOrUnavailable
    }
  }

  internal fun parseReleaseResponse(
    jsonBody: String,
    currentVersion: String,
  ): UpdateCheckResult {
    val release = json.decodeFromString<GitHubRelease>(jsonBody)
    if (release.tagName.isBlank()) return UpdateCheckResult.OfflineOrUnavailable

    if (!isRemoteVersionNewer(release.tagName, currentVersion)) {
      return UpdateCheckResult.UpToDate
    }

    val apkUrl = release.assets
      .firstOrNull {
        it.name.endsWith(".apk", ignoreCase = true) &&
          it.browserDownloadUrl.startsWith("https://", ignoreCase = true)
      }
      ?.browserDownloadUrl

    val fallbackUrl = release.htmlUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
    val targetUrl = apkUrl ?: fallbackUrl ?: return UpdateCheckResult.OfflineOrUnavailable

    return UpdateCheckResult.UpdateAvailable(
      AvailableUpdate(
        versionTag = release.tagName.trim(),
        releaseTitle = release.name.ifBlank { release.tagName.trim() },
        notes = release.body.trim(),
        actionUrl = targetUrl,
      )
    )
  }

  internal fun isRemoteVersionNewer(remoteTag: String, currentVersion: String): Boolean {
    val remoteParts = normalizeVersionParts(remoteTag)
    val currentParts = normalizeVersionParts(currentVersion)
    if (remoteParts.isEmpty()) return false

    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val c = currentParts.getOrElse(i) { 0 }
      if (r != c) return r > c
    }
    return false
  }

  private fun normalizeVersionParts(raw: String): List<Int> {
    val cleaned = raw.trim()
      .removePrefix("v")
      .removePrefix("V")
      .substringBefore("-")
      .substringBefore("+")
    if (cleaned.isBlank()) return emptyList()
    return cleaned.split(".").map { segment ->
      segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
  }
}
