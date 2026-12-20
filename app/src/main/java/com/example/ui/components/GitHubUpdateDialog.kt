package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.util.Formatters
import com.example.update.AvailableUpdate
import com.example.update.UpdatePhase
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GitHubUpdateDialog(
  phase: UpdatePhase,
  onStartDownload: (AvailableUpdate) -> Unit,
  onInstallNow: (AvailableUpdate, String) -> Unit,
  onOpenUnknownSources: () -> Unit,
  onCleanAndFinish: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (phase is UpdatePhase.Idle) return

  val isDismissable = phase !is UpdatePhase.Downloading && phase !is UpdatePhase.Verifying

  FloatingModalPortal(
    onDismissRequest = { if (isDismissable) onDismiss() },
    dismissOnBackPress = isDismissable,
    dismissOnClickOutside = isDismissable,
  ) { closeThen ->
    FloatingModalSurface {
      val palette = LocalMotoPalette.current
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        when (phase) {
          UpdatePhase.Idle -> Unit

          UpdatePhase.Checking -> {
            CircularProgressIndicator(color = palette.primary)
            Spacer(modifier = Modifier.height(14.dp))
            Text("Memeriksa Rilis GitHub...", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("Mencari versi terbaru MotoLog", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          }

          is UpdatePhase.UpToDate -> {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.safeColor, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Aplikasi Sudah Terbaru", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Anda menggunakan MotoLog v${phase.currentVersion}.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
            Spacer(modifier = Modifier.height(18.dp))
            Button(
              onClick = { closeThen(onDismiss) },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("Tutup")
            }
          }

          is UpdatePhase.UpdateAvailable -> {
            val u = phase.update
            Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = palette.primary, modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(u.releaseTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, fontWeight = FontWeight.Bold)
            Text(
              text = "v${BuildConfig.VERSION_NAME} → v${u.latestVersion}" + if (u.apkSizeBytes > 0) " • ${Formatters.bytesReadable(u.apkSizeBytes)}" else "",
              style = MaterialTheme.typography.labelLarge,
              color = palette.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = palette.surfaceVariant,
              modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
            ) {
              Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                Text("What's New & Changelog:", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(u.changelogBody, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
              }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = { closeThen(onDismiss) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Nanti")
              }
              Button(
                onClick = { onStartDownload(u) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("start_download_update_btn"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Unduh & Pasang")
              }
            }
          }

          is UpdatePhase.Downloading -> {
            TachometerDownloadVisualizer(
              fraction = phase.fraction,
              statusTitle = "Mengunduh Pembaruan",
              centerText = "${(phase.fraction * 100).toInt()}%",
              subMetric = "${Formatters.bytesReadable(phase.bytesRead)} / ${Formatters.bytesReadable(phase.totalBytes)}",
              speedText = "${Formatters.bytesReadable(phase.speedBytesPerSec)}/s",
            )
          }

          is UpdatePhase.Verifying -> {
            TachometerDownloadVisualizer(
              fraction = 1f,
              statusTitle = "Memverifikasi Paket APK",
              centerText = "OK",
              subMetric = "Menyiapkan installer sistem...",
              speedText = "v${phase.update.latestVersion}",
            )
          }

          is UpdatePhase.PermissionRequired -> {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.warningColor, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Izin Instalasi Diperlukan", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Aktifkan izin 'Instal aplikasi dari sumber ini' untuk MotoLog di pengaturan perangkat, lalu ketuk Pasang Sekarang.",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textMuted,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
              onClick = onOpenUnknownSources,
              colors = ButtonDefaults.buttonColors(containerColor = palette.warningColor, contentColor = palette.onPrimary),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("Buka Pengaturan Izin")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = { closeThen(onDismiss) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Tutup")
              }
              Button(
                onClick = { onInstallNow(phase.update, phase.apkFilePath) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Pasang")
              }
            }
          }

          is UpdatePhase.ReadyToInstall, is UpdatePhase.Installing -> {
            val update =
              if (phase is UpdatePhase.ReadyToInstall) phase.update
              else (phase as UpdatePhase.Installing).update
            val path =
              if (phase is UpdatePhase.ReadyToInstall) phase.apkFilePath
              else (phase as UpdatePhase.Installing).apkFilePath

            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = palette.primary, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Memasang MotoLog v${update.latestVersion}", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Ikuti konfirmasi pemasangan sistem Android. File APK sementara akan dihapus otomatis setelah pemasangan selesai.",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textMuted,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = onCleanAndFinish,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Selesai & Bersihkan")
              }
              Button(
                onClick = { onInstallNow(update, path) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Buka Installer")
              }
            }
          }

          is UpdatePhase.CompletedAndCleaned -> {
            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = palette.safeColor, modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Cache Pembaruan Dibersihkan", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text("File instalasi sementara telah dihapus otomatis dari perangkat.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = { closeThen(onDismiss) },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("Oke")
            }
          }

          is UpdatePhase.Error -> {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.dangerColor, modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Gagal Memeriksa / Mengunduh", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(phase.message, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
              onClick = { closeThen(onDismiss) },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("Tutup")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TachometerDownloadVisualizer(
  fraction: Float,
  statusTitle: String,
  centerText: String,
  subMetric: String,
  speedText: String,
) {
  val palette = LocalMotoPalette.current
  val animatedFraction by
    animateFloatAsState(
      targetValue = fraction.coerceIn(0f, 1f),
      animationSpec = tween(220, easing = FastOutSlowInEasing),
      label = "downloadGauge",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "workshopAnim")
  val gearAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
      label = "gearSpin",
    )
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
      label = "pulse",
    )

  Text(text = statusTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
  Spacer(modifier = Modifier.height(14.dp))

  Box(contentAlignment = Alignment.Center, modifier = Modifier.size(164.dp)) {
    Canvas(modifier = Modifier.size(164.dp)) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.minDimension * 0.40f

      // Spinning mechanical ticks ring
      rotate(gearAngle, pivot = center) {
        val ticks = 18
        for (i in 0 until ticks) {
          val rad = Math.toRadians((i * (360f / ticks)).toDouble())
          val inner = radius * 1.07f
          val outer = radius * 1.17f
          drawLine(
            color = palette.primary.copy(alpha = 0.25f * pulseAlpha),
            start = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat()),
            end = Offset(center.x + (outer * cos(rad)).toFloat(), center.y + (outer * sin(rad)).toFloat()),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
          )
        }
      }

      // Base gauge track (270 deg)
      drawArc(
        color = palette.surfaceVariant,
        startAngle = 135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 16f, cap = StrokeCap.Round),
      )

      // Active gradient tachometer sweep
      drawArc(
        brush = Brush.sweepGradient(listOf(palette.secondary, palette.primary, palette.secondary)),
        startAngle = 135f,
        sweepAngle = 270f * animatedFraction,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 16f, cap = StrokeCap.Round),
      )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = centerText,
        style = MaterialTheme.typography.headlineMedium,
        color = palette.primary,
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = speedText,
        style = MaterialTheme.typography.labelSmall,
        color = palette.secondary,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }

  Spacer(modifier = Modifier.height(10.dp))
  Text(text = subMetric, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
}
