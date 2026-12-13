package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMotoPalette

data class TutorialStepSpec(
  val targetKey: String,
  val title: String,
  val description: String,
)

private val AllTutorialSteps =
  listOf(
    TutorialStepSpec(
      targetKey = "vehicle_switcher",
      title = "Multi-Kendaraan Cepat",
      description =
        "Pilih motor atau mobil yang sedang aktif, atau ketuk '+ Kendaraan' untuk menambah unit baru.",
    ),
    TutorialStepSpec(
      targetKey = "empty_add_vehicle",
      title = "Tambah Kendaraan Pertama",
      description =
        "Mulai dengan menambahkan sepeda motor atau mobil pertama Anda beserta angka odometer terkini.",
    ),
    TutorialStepSpec(
      targetKey = "quick_actions",
      title = "Catat Servis & BBM Instan",
      description =
        "Gunakan tombol ini untuk mencatat perawatan berkala atau pembelian BBM lengkap dengan preset editable.",
    ),
    TutorialStepSpec(
      targetKey = "service_estimate",
      title = "Estimasi Servis Berikutnya",
      description =
        "MotoLog menggabungkan jarak kilometer (km) dan interval hari untuk memantau jadwal servis terdekat.",
    ),
    TutorialStepSpec(
      targetKey = "monthly_chart",
      title = "Grafik Pengeluaran Bulanan",
      description =
        "Sentuh batang grafik untuk melihat rincian biaya Servis vs BBM setiap bulan dalam 6 bulan terakhir.",
    ),
    TutorialStepSpec(
      targetKey = "bottom_nav_bar",
      title = "Riwayat Terpisah & Pengaturan",
      description =
        "Riwayat Perawatan dan Pembelian BBM terpisah rapi. Buka Pengaturan untuk tema, font, backup lokal, dan update GitHub.",
    ),
    TutorialStepSpec(
      targetKey = "tutorial_trigger_button",
      title = "Putar Ulang Panduan",
      description =
        "Kapan pun Anda butuh panduan ini lagi, cukup ketuk tombol tanda tanya di pojok kanan atas.",
    ),
  )

fun activeTutorialStepsFor(hasVehicle: Boolean, targetBounds: Map<String, Rect>): List<TutorialStepSpec> {
  return AllTutorialSteps.filter { step ->
    when (step.targetKey) {
      "empty_add_vehicle" -> !hasVehicle
      "quick_actions", "service_estimate", "monthly_chart" -> hasVehicle
      else -> targetBounds.containsKey(step.targetKey) || step.targetKey != "bottom_nav_bar"
    }
  }.filter { step ->
    // Keep only steps that have registered bounds OR are guaranteed vehicle-mode items that auto-scroll into view
    targetBounds.containsKey(step.targetKey) ||
      (hasVehicle && step.targetKey in setOf("quick_actions", "service_estimate", "monthly_chart"))
  }.ifEmpty {
    AllTutorialSteps.filter { targetBounds.containsKey(it.targetKey) }
  }
}

@Composable
fun InteractiveTutorialOverlay(
  visible: Boolean,
  hasVehicle: Boolean,
  stepIndex: Int,
  targetBounds: Map<String, Rect>,
  onStepChange: (Int) -> Unit,
  onFinish: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val density = LocalDensity.current

  AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
    val steps = remember(hasVehicle, targetBounds.keys.toSet()) {
      activeTutorialStepsFor(hasVehicle, targetBounds)
    }
    if (steps.isEmpty()) return@AnimatedVisibility

    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]

    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardHeightPx by remember { mutableIntStateOf(0) }

    val rawRect = targetBounds[step.targetKey]
    val translatedTarget =
      rawRect?.let { r ->
        Rect(
          left = r.left - overlayOrigin.x,
          top = r.top - overlayOrigin.y,
          right = r.right - overlayOrigin.x,
          bottom = r.bottom - overlayOrigin.y,
        )
      }

    val paddedTarget =
      if (translatedTarget != null) {
        val pad = with(density) { 6.dp.toPx() }
        Rect(
          left = (translatedTarget.left - pad).coerceAtLeast(0f),
          top = (translatedTarget.top - pad).coerceAtLeast(0f),
          right = translatedTarget.right + pad,
          bottom = translatedTarget.bottom + pad,
        )
      } else {
        with(density) {
          Rect(
            left = 24.dp.toPx(),
            top = 120.dp.toPx(),
            right = 320.dp.toPx(),
            bottom = 200.dp.toPx(),
          )
        }
      }

    val animatedRect by
      animateRectAsState(
        targetValue = paddedTarget,
        animationSpec = tween(260),
        label = "spotlightRect",
      )

    val pulseBorderAlpha by
      rememberInfiniteTransition(label = "spotlightPulse")
        .animateFloat(
          initialValue = 0.55f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
          label = "borderAlpha",
        )

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize().onGloballyPositioned { coords ->
          overlayOrigin = coords.positionInRoot()
        }
    ) {
      val fullHeightPx = with(density) { maxHeight.toPx() }
      val cornerPx = with(density) { 18.dp.toPx() }

      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
      ) {
        drawRect(color = Color.Black.copy(alpha = 0.76f))

        drawRoundRect(
          color = Color.Transparent,
          topLeft = Offset(animatedRect.left, animatedRect.top),
          size = Size(animatedRect.width, animatedRect.height),
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          blendMode = BlendMode.Clear,
        )

        drawRoundRect(
          color = palette.primary.copy(alpha = pulseBorderAlpha),
          topLeft = Offset(animatedRect.left, animatedRect.top),
          size = Size(animatedRect.width, animatedRect.height),
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          style = Stroke(width = 5f),
        )
      }

      val gapPx = with(density) { 14.dp.toPx() }
      val minTopPx = with(density) { 56.dp.toPx() }
      val maxBottomMarginPx = with(density) { 88.dp.toPx() }
      val measuredCardHeight = if (cardHeightPx > 0) cardHeightPx.toFloat() else with(density) { 200.dp.toPx() }

      val spaceBelow = fullHeightPx - animatedRect.bottom - maxBottomMarginPx
      val placeBelow = spaceBelow >= measuredCardHeight + gapPx || animatedRect.center.y < fullHeightPx * 0.45f

      val rawCardTop =
        if (placeBelow) {
          animatedRect.bottom + gapPx
        } else {
          animatedRect.top - measuredCardHeight - gapPx
        }
      val clampedCardTop =
        rawCardTop.coerceIn(
          minimumValue = minTopPx,
          maximumValue = (fullHeightPx - measuredCardHeight - maxBottomMarginPx).coerceAtLeast(minTopPx),
        ).toInt()

      Box(
        modifier =
          Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
      ) {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .onSizeChanged { cardHeightPx = it.height }
              .offset { IntOffset(0, clampedCardTop) },
          shape = RoundedCornerShape(20.dp),
          color = palette.surface,
          border = BorderStroke(1.5.dp, palette.primary),
          shadowElevation = 12.dp,
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Tutorial ${safeIndex + 1}/${steps.size}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.primary,
                fontWeight = FontWeight.Bold,
              )
              TextButton(
                onClick = onFinish,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("tutorial_skip_btn"),
              ) {
                Text("Lewati", color = palette.textMuted)
              }
            }

            Text(
              text = step.title,
              style = MaterialTheme.typography.titleMedium,
              color = palette.textPrimary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = step.description,
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textMuted,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (safeIndex > 0) {
                OutlinedButton(
                  onClick = { onStepChange(safeIndex - 1) },
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Text("Kembali")
                }
              }
              Button(
                onClick = {
                  if (safeIndex < steps.lastIndex) {
                    onStepChange(safeIndex + 1)
                  } else {
                    onFinish()
                  }
                },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                  ),
                modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("tutorial_next_btn"),
              ) {
                Text(if (safeIndex == steps.lastIndex) "Selesai" else "Lanjut")
              }
            }
          }
        }
      }
    }
  }
}
