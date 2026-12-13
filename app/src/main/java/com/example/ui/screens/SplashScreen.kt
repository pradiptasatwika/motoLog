package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.LocalMotoPalette
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
  val palette = LocalMotoPalette.current

  val wheelScale = remember { Animatable(0.45f) }
  val wheelRotation = remember { Animatable(-120f) }
  val arcSweep = remember { Animatable(0f) }
  val needleProgress = remember { Animatable(0f) }
  val textAlpha = remember { Animatable(0f) }
  val loadingBarProgress = remember { Animatable(0f) }

  val infinitePulse by
    rememberInfiniteTransition(label = "splashPulse")
      .animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing)),
        label = "glow",
      )

  LaunchedEffect(Unit) {
    launch {
      wheelScale.animateTo(
        1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 260f),
      )
    }
    launch {
      wheelRotation.animateTo(
        0f,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
      )
    }
    launch {
      delay(200)
      arcSweep.animateTo(270f, animationSpec = tween(850, easing = FastOutSlowInEasing))
    }
    launch {
      delay(350)
      needleProgress.animateTo(
        1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 220f),
      )
    }
    launch {
      delay(450)
      textAlpha.animateTo(1f, animationSpec = tween(450))
    }
    launch {
      loadingBarProgress.animateTo(1f, animationSpec = tween(1750, easing = LinearEasing))
    }
    delay(1900)
    onFinished()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.radialGradient(
            colors =
              listOf(
                palette.primary.copy(alpha = 0.16f),
                palette.background,
                palette.background,
              ),
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(24.dp),
    ) {
      Canvas(modifier = Modifier.size(164.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.36f * wheelScale.value

        // Subtle outer ambient glow
        drawCircle(
          color = palette.primary.copy(alpha = 0.10f * infinitePulse),
          radius = baseRadius * 1.38f,
          center = center,
        )

        // Rotating gear / wheel teeth ring
        rotate(degrees = wheelRotation.value, pivot = center) {
          val toothCount = 12
          val outerR = baseRadius * 1.15f
          val innerR = baseRadius * 0.94f
          for (i in 0 until toothCount) {
            val angleDeg = i * (360f / toothCount)
            val rad = Math.toRadians(angleDeg.toDouble())
            val p1 =
              Offset(
                center.x + (innerR * cos(rad)).toFloat(),
                center.y + (innerR * sin(rad)).toFloat(),
              )
            val p2 =
              Offset(
                center.x + (outerR * cos(rad)).toFloat(),
                center.y + (outerR * sin(rad)).toFloat(),
              )
            drawLine(
              color = palette.textPrimary.copy(alpha = 0.85f),
              start = p1,
              end = p2,
              strokeWidth = 10f,
              cap = StrokeCap.Round,
            )
          }

          drawCircle(
            color = palette.textPrimary.copy(alpha = 0.9f),
            radius = baseRadius * 0.90f,
            center = center,
            style = Stroke(width = 8f),
          )
        }

        // Odometer sweep arc
        val arcDiameter = baseRadius * 1.48f
        drawArc(
          color = palette.primary,
          startAngle = 135f,
          sweepAngle = arcSweep.value,
          useCenter = false,
          topLeft = Offset(center.x - arcDiameter / 2f, center.y - arcDiameter / 2f),
          size = Size(arcDiameter, arcDiameter),
          style = Stroke(width = 7f, cap = StrokeCap.Round),
        )

        // Pen nib / odometer needle pointing upper-right
        val needleAngle = -140f + (185f * needleProgress.value)
        rotate(degrees = needleAngle, pivot = center) {
          val nibLength = baseRadius * 0.96f
          val tailLength = baseRadius * 0.38f
          val path =
            Path().apply {
              moveTo(center.x + nibLength, center.y)
              lineTo(center.x + 8f, center.y - 12f)
              lineTo(center.x - tailLength, center.y)
              lineTo(center.x + 8f, center.y + 12f)
              close()
            }
          drawPath(path = path, color = palette.primary)
          drawCircle(color = palette.background, radius = 6f, center = center)
          drawCircle(color = palette.textPrimary, radius = 3.5f, center = center)
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.alpha(textAlpha.value),
      ) {
        Text(
          text = "MotoLog",
          style = MaterialTheme.typography.displaySmall,
          color = palette.textPrimary,
          fontWeight = FontWeight.ExtraBold,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
          modifier =
            Modifier.background(
                color = palette.primary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
              )
              .border(1.dp, palette.primary.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
              .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = palette.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Logbook Servis & BBM Kendaraan",
        style = MaterialTheme.typography.bodyMedium,
        color = palette.textMuted,
        modifier = Modifier.alpha(textAlpha.value),
      )

      Spacer(modifier = Modifier.height(28.dp))

      // Telemetry style loading bar
      Box(
        modifier =
          Modifier.width(180.dp)
            .height(5.dp)
            .background(palette.surfaceVariant, RoundedCornerShape(999.dp))
      ) {
        Box(
          modifier =
            Modifier.width(180.dp * loadingBarProgress.value)
              .height(5.dp)
              .background(
                Brush.horizontalGradient(listOf(palette.secondary, palette.primary)),
                RoundedCornerShape(999.dp),
              )
        )
      }
    }
  }
}
