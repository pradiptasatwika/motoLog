package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class GitHubUpdateManager(private val context: Context) {

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val releaseAdapter = moshi.adapter(GitHubReleaseDto::class.java)

  private fun updatesDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

  fun cleanupUpdateFiles(): Int {
    val dir = File(context.cacheDir, "updates")
    if (!dir.exists()) return 0
    var deletedCount = 0
    dir.listFiles()?.forEach { file ->
      if (file.delete()) deletedCount++
    }
    return deletedCount
  }

  suspend fun checkLatestRelease(repoInput: String): Result<UpdatePhase> =
    withContext(Dispatchers.IO) {
      val repo = normalizeRepoSlug(repoInput)
      if (repo == null) {
        return@withContext Result.failure(
          IllegalArgumentException(
            "Format repositori GitHub belum diisi atau tidak valid. Gunakan format owner/repo (contoh: ekofebri/motolog)."
          )
        )
      }

      try {
        val request =
          Request.Builder()
            .url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MotoLog-Android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
          if (response.code == 404) {
            return@withContext Result.failure(
              IllegalStateException("Rilis belum ditemukan di repositori $repo.")
            )
          }
          if (!response.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("Gagal terhubung ke GitHub (HTTP ${response.code}).")
            )
          }
          val bodyString =
            response.body?.string()
              ?: return@withContext Result.failure(IllegalStateException("Respons GitHub kosong."))

          val dto =
            releaseAdapter.fromJson(bodyString)
              ?: return@withContext Result.failure(
                IllegalStateException("Gagal membaca metadata rilis GitHub.")
              )

          val remoteVersion = cleanVersion(dto.tagName)
          val localVersion = cleanVersion(BuildConfig.VERSION_NAME)

          if (compareVersions(remoteVersion, localVersion) <= 0) {
            return@withContext Result.success(UpdatePhase.UpToDate(BuildConfig.VERSION_NAME))
          }

          val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
          val available =
            AvailableUpdate(
              latestVersion = remoteVersion,
              releaseTitle = dto.name?.ifBlank { "MotoLog v$remoteVersion" } ?: "MotoLog v$remoteVersion",
              changelogBody =
                dto.body?.ifBlank { "Pembaruan performa dan perbaikan bug." }
                  ?: "Pembaruan performa dan perbaikan bug.",
              publishedAt = dto.publishedAt?.take(10) ?: "",
              releaseUrl = dto.htmlUrl,
              apkDownloadUrl = apkAsset?.browserDownloadUrl,
              apkFileName = apkAsset?.name,
              apkSizeBytes = apkAsset?.size ?: 0L,
            )

          Result.success(UpdatePhase.UpdateAvailable(available))
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  fun downloadUpdate(update: AvailableUpdate): Flow<UpdatePhase> =
    flow {
        val url = update.apkDownloadUrl
        if (url.isNullOrBlank()) {
          emit(UpdatePhase.Error("Rilis v${update.latestVersion} belum melampirkan file .apk."))
          return@flow
        }

        cleanupUpdateFiles()
        val safeName =
          (update.apkFileName ?: "MotoLog-v${update.latestVersion}.apk")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(updatesDir(), safeName)

        emit(UpdatePhase.Downloading(update, 0L, update.apkSizeBytes, 0L, 0f))

        val request =
          Request.Builder()
            .url(url)
            .header("User-Agent", "MotoLog-Android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            emit(UpdatePhase.Error("Gagal mengunduh APK (HTTP ${response.code})."))
            return@flow
          }
          val body =
            response.body
              ?: run {
                emit(UpdatePhase.Error("File APK dari server kosong."))
                return@flow
              }

          val contentLength =
            body.contentLength().takeIf { it > 0L } ?: update.apkSizeBytes.coerceAtLeast(1L)

          body.byteStream().use { input ->
            FileOutputStream(targetFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              var totalRead = 0L
              var lastEmitTime = System.currentTimeMillis()
              var bytesSinceLastEmit = 0L

              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                totalRead += read
                bytesSinceLastEmit += read

                val now = System.currentTimeMillis()
                val elapsed = now - lastEmitTime
                if (elapsed >= 120L || totalRead == contentLength) {
                  val speed = if (elapsed > 0) (bytesSinceLastEmit * 1000L) / elapsed else 0L
                  val fraction =
                    (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                  emit(
                    UpdatePhase.Downloading(
                      update = update,
                      bytesRead = totalRead,
                      totalBytes = contentLength,
                      speedBytesPerSec = speed,
                      fraction = fraction,
                    )
                  )
                  lastEmitTime = now
                  bytesSinceLastEmit = 0L
                }
              }
              output.flush()
            }
          }
        }

        emit(UpdatePhase.Verifying(update))
        delay(650)

        if (!targetFile.exists() || targetFile.length() <= 0L) {
          emit(UpdatePhase.Error("File unduhan APK korup atau tidak ditemukan."))
          return@flow
        }

        emit(UpdatePhase.ReadyToInstall(update, targetFile.absolutePath))
      }
      .flowOn(Dispatchers.IO)

  fun canInstallPackages(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun createUnknownSourcesSettingsIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun launchApkInstaller(apkFilePath: String): Boolean {
    val file = File(apkFilePath)
    if (!file.exists()) return false

    val uri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    val installIntent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(installIntent)
    return true
  }

  companion object {
    fun normalizeRepoSlug(raw: String): String? {
      val trimmed =
        raw.trim()
          .removePrefix("https://github.com/")
          .removePrefix("http://github.com/")
          .removeSuffix("/")
          .removeSuffix(".git")
      val parts = trimmed.split("/")
      if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
      return "${parts[0]}/${parts[1]}"
    }

    fun cleanVersion(version: String): String {
      return version.trim().removePrefix("v").removePrefix("V")
    }

    fun compareVersions(v1: String, v2: String): Int {
      val p1 = cleanVersion(v1).split(".", "-", "+").mapNotNull { it.toIntOrNull() }
      val p2 = cleanVersion(v2).split(".", "-", "+").mapNotNull { it.toIntOrNull() }
      val maxLen = maxOf(p1.size, p2.size)
      for (i in 0 until maxLen) {
        val a = p1.getOrElse(i) { 0 }
        val b = p2.getOrElse(i) { 0 }
        if (a != b) return a.compareTo(b)
      }
      return 0
    }
  }
}
