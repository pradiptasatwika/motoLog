package com.example.update

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
  val name: String,
  @Json(name = "browser_download_url") val browserDownloadUrl: String,
  val size: Long = 0L,
  @Json(name = "content_type") val contentType: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
  @Json(name = "tag_name") val tagName: String,
  val name: String? = null,
  val body: String? = null,
  @Json(name = "published_at") val publishedAt: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
  val assets: List<GitHubAssetDto> = emptyList(),
)

data class AvailableUpdate(
  val latestVersion: String,
  val releaseTitle: String,
  val changelogBody: String,
  val publishedAt: String,
  val releaseUrl: String,
  val apkDownloadUrl: String?,
  val apkFileName: String?,
  val apkSizeBytes: Long,
)

sealed interface UpdatePhase {
  data object Idle : UpdatePhase

  data object Checking : UpdatePhase

  data class UpToDate(val currentVersion: String) : UpdatePhase

  data class UpdateAvailable(val update: AvailableUpdate) : UpdatePhase

  data class Downloading(
    val update: AvailableUpdate,
    val bytesRead: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val fraction: Float,
  ) : UpdatePhase

  data class Verifying(val update: AvailableUpdate) : UpdatePhase

  data class ReadyToInstall(val update: AvailableUpdate, val apkFilePath: String) : UpdatePhase

  data class Installing(val update: AvailableUpdate, val apkFilePath: String) : UpdatePhase

  data class PermissionRequired(val update: AvailableUpdate, val apkFilePath: String) : UpdatePhase

  data class CompletedAndCleaned(val versionName: String) : UpdatePhase

  data class Error(val message: String) : UpdatePhase
}
