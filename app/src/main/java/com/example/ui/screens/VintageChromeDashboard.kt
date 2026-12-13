package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VehicleEntity
import com.example.data.repository.MonthlyExpensePoint
import com.example.data.repository.ServiceEstimateItem
import com.example.data.repository.ServiceUrgency
import com.example.data.repository.VehicleSummary
import com.example.ui.util.Formatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private object VintageColors {
  val WalnutDark = Color(0xFF281209)
  val WalnutMid = Color(0xFF562814)
  val WalnutLight = Color(0xFF7A3B1C)
  val WalnutSeam = Color(0xFF190A04)

  val CreamDial = Color(0xFFF3E7CE)
  val CreamDialEdge = Color(0xFFDFCEAC)
  val DialInk = Color(0xFF2B170C)
  val DialRingInk = Color(0xFF7C5A3C)

  val ChromeBright = Color(0xFFF2F5F8)
  val ChromeMid = Color(0xFF9AA1AA)
  val ChromeDark = Color(0xFF4D535B)

  val IvoryText = Color(0xFFF7EBD5)
  val IvoryMuted = Color(0xFFD6BC97)
  val AmberAccent = Color(0xFFF4A24E)
  val VintageRed = Color(0xFFC8432E)
  val VintageTeal = Color(0xFF5AB8B0)
  val VintageGreen = Color(0xFF56A868)
}

@Composable
fun VintageChromeDashboard(
  summary: VehicleSummary,
  monthlyExpenses: List<MonthlyExpensePoint>,
  needsFallbackScroll: Boolean,
  onEditVehicle: (VehicleEntity) -> Unit,
  onAddService: () -> Unit,
  onAddFuel: () -> Unit,
  onShowAllEstimates: () -> Unit,
  onOpenServiceHistory: () -> Unit,
  onOpenFuelHistory: () -> Unit,
  onRegisterTutorialBounds: (String, Rect?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val vehicle = summary.vehicle
  val primaryEstimate = summary.nextEstimates.firstOrNull()

  val walnutBgBrush =
    Brush.verticalGradient(
      colors =
        listOf(
          VintageColors.WalnutLight,
          VintageColors.WalnutMid,
          VintageColors.WalnutDark,
        )
    )
  val chromeBorderBrush =
    Brush.linearGradient(
      colors =
        listOf(
          VintageColors.ChromeBright,
          VintageColors.ChromeDark,
          VintageColors.ChromeBright,
          VintageColors.ChromeMid,
        )
    )

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(walnutBgBrush)
        .border(1.5.dp, VintageColors.ChromeMid.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
        .drawBehind {
          // Subtle burl walnut vertical sheen & panel contour grooves
          val grooveColors =
            listOf(0.06f, 0.14f, 0.24f, 0.76f, 0.86f, 0.94f)
          grooveColors.forEach { ratio ->
            val x = size.width * ratio
            drawLine(
              color = VintageColors.WalnutSeam.copy(alpha = 0.24f),
              start = Offset(x, 0f),
              end = Offset(x, size.height),
              strokeWidth = 2.dp.toPx(),
            )
          }
          // Top chrome highlight specular band
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                startY = 0f,
                endY = 26.dp.toPx(),
              ),
            size = Size(size.width, 26.dp.toPx()),
          )
        }
        .padding(horizontal = 12.dp, vertical = 10.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Baris Nama Kendaraan & Tombol Edit di Panel Kayu Atas
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = vehicle.name,
            style = MaterialTheme.typography.titleSmall,
            color = VintageColors.IvoryText,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val subtitle =
            listOf(vehicle.brandModel, vehicle.plateNumber)
              .filter { it.isNotBlank() }
              .joinToString(" • ")
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = VintageColors.IvoryMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          onClick = { onEditVehicle(vehicle) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("vintage_edit_vehicle_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Ubah Kendaraan",
            tint = VintageColors.IvoryText,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Zona Atas Simetris: Slot Vertikal Kiri (BBM) | Speedometer Odometer Besar | Slot Vertikal Kanan (Servis)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        VerticalChromeSlotGauge(
          title = "BBM",
          primaryValue = summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "-",
          footerLabel = summary.lastFuel?.fuelName ?: "Belum ada",
          footerSub =
            summary.lastFuel?.let { Formatters.rupiahCompact(it.totalCost) } ?: "Ketuk cek",
          accentColor = VintageColors.VintageTeal,
          fillFraction = ((summary.averageKmPerLiter ?: 0.0) / 55.0).toFloat().coerceIn(0.18f, 0.92f),
          chromeBrush = chromeBorderBrush,
          onClick = onOpenFuelHistory,
          modifier = Modifier.weight(0.75f).testTag("vintage_left_fuel_slot"),
        )

        MainSpeedoOdometerDial(
          odometerKm = vehicle.currentOdometerKm,
          chromeBrush = chromeBorderBrush,
          modifier = Modifier.weight(1.55f),
        )

        VerticalChromeSlotGauge(
          title = "BLN INI",
          primaryValue = Formatters.rupiahCompact(summary.thisMonthServiceCost + summary.thisMonthFuelCost),
          footerLabel = summary.lastService?.categoryName ?: "Belum servis",
          footerSub =
            summary.lastService?.let { Formatters.dateShort(it.dateMillis) } ?: "Ketuk cek",
          accentColor = VintageColors.AmberAccent,
          fillFraction =
            (((summary.thisMonthServiceCost + summary.thisMonthFuelCost) / 1_500_000.0).toFloat())
              .coerceIn(0.18f, 0.92f),
          chromeBrush = chromeBorderBrush,
          onClick = onOpenServiceHistory,
          modifier = Modifier.weight(0.75f).testTag("vintage_right_service_slot"),
        )
      }

      // Zona Tengah: Kenop Kiri (Catat Servis) | Sub-Dial Servis | Kenop Kanan (Catat BBM)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { onRegisterTutorialBounds("quick_actions", it.boundsInRoot()) },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IvoryDashboardKnobButton(
          label = "Servis",
          icon = Icons.Rounded.Build,
          ringAccent = VintageColors.VintageRed,
          chromeBrush = chromeBorderBrush,
          onClick = onAddService,
          modifier = Modifier.testTag("quick_add_service_btn"),
        )

        ServiceSubDialGauge(
          estimate = primaryEstimate,
          totalEstimatesCount = summary.nextEstimates.size,
          chromeBrush = chromeBorderBrush,
          onClick = {
            if (primaryEstimate == null) onAddService() else onShowAllEstimates()
          },
          modifier =
            Modifier.onGloballyPositioned {
                onRegisterTutorialBounds("service_estimate", it.boundsInRoot())
              }
              .testTag("vintage_service_subdial"),
        )

        IvoryDashboardKnobButton(
          label = "BBM",
          icon = Icons.Rounded.LocalGasStation,
          ringAccent = VintageColors.VintageTeal,
          chromeBrush = chromeBorderBrush,
          onClick = onAddFuel,
          modifier = Modifier.testTag("quick_add_fuel_btn"),
        )
      }

      // Zona Bawah: Kisi Louver Kayu + Grafik Pengeluaran 6 Bulan Terintegrasi
      LouveredGrilleExpenseChart(
        points = monthlyExpenses,
        modifier =
          Modifier.fillMaxWidth()
            .then(if (!needsFallbackScroll) Modifier.weight(1f, fill = false) else Modifier)
            .onGloballyPositioned { onRegisterTutorialBounds("monthly_chart", it.boundsInRoot()) },
      )
    }
  }
}

@Composable
private fun MainSpeedoOdometerDial(
  odometerKm: Int,
  chromeBrush: Brush,
  modifier: Modifier = Modifier,
) {
  val odometerDigits = remember(odometerKm) {
    odometerKm.coerceIn(0, 999999).toString().padStart(6, '0')
  }
  val needleFraction = ((odometerKm % 10000) / 10000f).coerceIn(0.12f, 0.88f)
  val animatedNeedle by animateFloatAsState(
    targetValue = needleFraction,
    animationSpec = tween(650),
    label = "vintage_speedo_needle",
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(146.dp)
          .clip(CircleShape)
          .background(chromeBrush)
          .padding(5.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(VintageColors.CreamDial, VintageColors.CreamDialEdge),
            )
          )
          .border(1.dp, VintageColors.ChromeDark.copy(alpha = 0.5f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Concentric vintage rings like the Rod & Custom speedometer
        listOf(0.84f, 0.72f, 0.60f, 0.48f).forEach { r ->
          drawCircle(
            color = VintageColors.DialRingInk.copy(alpha = 0.25f),
            radius = radius * r,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
          )
        }

        // Tick marks around 250° vintage dial arc
        val startAngle = 145f
        val sweep = 250f
        for (i in 0..14) {
          val deg = startAngle + (sweep * i / 14f)
          val rad = (deg * PI / 180.0).toFloat()
          val inner = radius * if (i % 2 == 0) 0.78f else 0.84f
          val outer = radius * 0.95f
          drawLine(
            color = VintageColors.DialInk.copy(alpha = if (i % 2 == 0) 0.85f else 0.45f),
            start = Offset(center.x + inner * cos(rad), center.y + inner * sin(rad)),
            end = Offset(center.x + outer * cos(rad), center.y + outer * sin(rad)),
            strokeWidth = if (i % 2 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        // Vintage pointer needle
        val needleDeg = startAngle + sweep * animatedNeedle
        val needleRad = (needleDeg * PI / 180.0).toFloat()
        val tip = Offset(center.x + radius * 0.74f * cos(needleRad), center.y + radius * 0.74f * sin(needleRad))
        drawLine(
          color = VintageColors.VintageRed,
          start = center,
          end = tip,
          strokeWidth = 2.6.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = VintageColors.DialInk,
          radius = 4.5.dp.toPx(),
          center = center,
        )
      }

      // Rolling mechanical odometer drum window inside the dial
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "ODOMETER",
          style = MaterialTheme.typography.labelSmall,
          color = VintageColors.DialInk.copy(alpha = 0.75f),
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.9.sp,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(4.dp))
              .background(VintageColors.WalnutSeam)
              .border(1.dp, VintageColors.ChromeMid, RoundedCornerShape(4.dp))
              .padding(horizontal = 4.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          odometerDigits.forEachIndexed { idx, ch ->
            val isLast = idx == odometerDigits.lastIndex
            Box(
              modifier =
                Modifier.background(
                    if (isLast) VintageColors.CreamDial else Color(0xFF1A1412),
                    RoundedCornerShape(2.dp),
                  )
                  .padding(horizontal = 2.5.dp, vertical = 1.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = ch.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isLast) VintageColors.DialInk else VintageColors.IvoryText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "${Formatters.km(odometerKm).removeSuffix(" km")} KM",
          style = MaterialTheme.typography.labelSmall,
          color = VintageColors.DialInk,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 10.sp,
        )
      }
    }
  }
}

@Composable
private fun VerticalChromeSlotGauge(
  title: String,
  primaryValue: String,
  footerLabel: String,
  footerSub: String,
  accentColor: Color,
  fillFraction: Float,
  chromeBrush: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(146.dp)
        .clip(RoundedCornerShape(36.dp))
        .background(chromeBrush)
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(3.5.dp)
        .clip(RoundedCornerShape(33.dp))
        .background(
          Brush.verticalGradient(
            colors = listOf(VintageColors.CreamDial, VintageColors.CreamDialEdge),
          )
        )
        .drawBehind {
          // Retro vertical scale ticks on left inner edge
          val tickCount = 7
          for (i in 1 until tickCount) {
            val y = size.height * (i / tickCount.toFloat())
            drawLine(
              color = VintageColors.DialRingInk.copy(alpha = 0.35f),
              start = Offset(4.dp.toPx(), y),
              end = Offset(10.dp.toPx(), y),
              strokeWidth = 1.dp.toPx(),
            )
          }
          // Subtle indicator bar on right inner edge
          val barHeight = (size.height * 0.6f) * fillFraction
          drawRoundRect(
            color = accentColor.copy(alpha = 0.85f),
            topLeft = Offset(size.width - 7.dp.toPx(), size.height * 0.8f - barHeight),
            size = Size(3.dp.toPx(), barHeight),
            cornerRadius = CornerRadius(4f, 4f),
          )
        }
        .padding(horizontal = 8.dp, vertical = 10.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = VintageColors.DialInk.copy(alpha = 0.7f),
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
      )
      Text(
        text = primaryValue,
        style = MaterialTheme.typography.labelMedium,
        color = VintageColors.DialInk,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = footerLabel,
          style = MaterialTheme.typography.labelSmall,
          color = VintageColors.DialInk.copy(alpha = 0.85f),
          fontSize = 9.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = footerSub,
          style = MaterialTheme.typography.labelSmall,
          color = VintageColors.DialRingInk,
          fontSize = 8.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ServiceSubDialGauge(
  estimate: ServiceEstimateItem?,
  totalEstimatesCount: Int,
  chromeBrush: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val statusColor =
    when (estimate?.urgency) {
      ServiceUrgency.OVERDUE -> VintageColors.VintageRed
      ServiceUrgency.SOON -> VintageColors.AmberAccent
      ServiceUrgency.SAFE -> VintageColors.VintageGreen
      null -> VintageColors.DialRingInk
    }
  val animatedSweep by animateFloatAsState(
    targetValue = estimate?.progressFraction?.coerceIn(0.08f, 1f) ?: 0.1f,
    animationSpec = tween(550),
    label = "vintage_subdial_needle",
  )

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(82.dp)
          .clip(CircleShape)
          .background(chromeBrush)
          .padding(3.5.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(VintageColors.CreamDial, VintageColors.CreamDialEdge),
            )
          ),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        listOf(0.82f, 0.62f).forEach { r ->
          drawCircle(
            color = VintageColors.DialRingInk.copy(alpha = 0.25f),
            radius = radius * r,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
          )
        }
        val startAngle = 145f
        val sweep = 250f
        drawArc(
          color = statusColor.copy(alpha = 0.85f),
          startAngle = startAngle,
          sweepAngle = sweep * animatedSweep,
          useCenter = false,
          style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
        val deg = startAngle + sweep * animatedSweep
        val rad = (deg * PI / 180.0).toFloat()
        drawLine(
          color = statusColor,
          start = center,
          end = Offset(center.x + radius * 0.72f * cos(rad), center.y + radius * 0.72f * sin(rad)),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = if (estimate == null) "--" else "${(estimate.progressFraction * 100).toInt()}%",
          style = MaterialTheme.typography.titleSmall,
          color = VintageColors.DialInk,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text =
            when (estimate?.urgency) {
              ServiceUrgency.OVERDUE -> "SERVIS"
              ServiceUrgency.SOON -> "SEGERA"
              ServiceUrgency.SAFE -> "AMAN"
              null -> "KOSONG"
            },
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
          fontWeight = FontWeight.Bold,
          fontSize = 8.sp,
        )
      }
    }

    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text =
        if (estimate == null) "Catat Servis"
        else {
          val suffix = if (totalEstimatesCount > 1) " ($totalEstimatesCount)" else ""
          "${estimate.categoryName}$suffix"
        },
      style = MaterialTheme.typography.labelSmall,
      color = VintageColors.IvoryText,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (estimate != null) {
      Text(
        text = Formatters.remainingKmText(estimate.remainingKm),
        style = MaterialTheme.typography.labelSmall,
        color = VintageColors.AmberAccent,
        fontSize = 10.sp,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun IvoryDashboardKnobButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  ringAccent: Color,
  chromeBrush: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 6.dp, vertical = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(50.dp)
          .clip(CircleShape)
          .background(chromeBrush)
          .padding(3.dp)
          .clip(CircleShape)
          .background(ringAccent.copy(alpha = 0.9f))
          .padding(2.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFFFAF2E3), VintageColors.CreamDialEdge),
            )
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = VintageColors.DialInk,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = VintageColors.IvoryText,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun LouveredGrilleExpenseChart(
  points: List<MonthlyExpensePoint>,
  modifier: Modifier = Modifier,
) {
  var selectedIndex by remember(points) {
    mutableIntStateOf((points.indexOfLast { it.totalCost > 0 }).takeIf { it >= 0 } ?: points.lastIndex)
  }
  val maxTotal = remember(points) { max(1.0, points.maxOfOrNull { it.totalCost } ?: 1.0) }
  val hasAnyExpense = remember(points) { points.any { it.totalCost > 0.0 } }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(VintageColors.WalnutSeam.copy(alpha = 0.36f))
        .drawBehind {
          // Vertical louvered wooden speaker slots inspired by the lower center console
          val slotCount = 13
          val step = size.width / (slotCount + 1)
          for (i in 1..slotCount) {
            val x = step * i
            drawLine(
              color = VintageColors.WalnutSeam.copy(alpha = 0.55f),
              start = Offset(x, 4.dp.toPx()),
              end = Offset(x, size.height - 4.dp.toPx()),
              strokeWidth = 3.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
        }
        .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Pengeluaran 6 Bulan",
        style = MaterialTheme.typography.labelLarge,
        color = VintageColors.IvoryText,
        fontWeight = FontWeight.Bold,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        VintageLegendDot(color = VintageColors.AmberAccent, label = "Servis")
        VintageLegendDot(color = VintageColors.VintageTeal, label = "BBM")
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    if (!hasAnyExpense) {
      Box(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Belum ada catatan pengeluaran.",
          style = MaterialTheme.typography.bodySmall,
          color = VintageColors.IvoryMuted,
        )
      }
    } else {
      Canvas(
        modifier =
          Modifier.fillMaxWidth()
            .height(64.dp)
            .pointerInput(points) {
              detectTapGestures { offset ->
                if (points.isNotEmpty()) {
                  val slotWidth = size.width.toFloat() / points.size
                  selectedIndex = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                }
              }
            }
      ) {
        val chartBottom = size.height - 4f
        val chartTop = 6f
        val usableHeight = chartBottom - chartTop
        val slotWidth = size.width / points.size.coerceAtLeast(1)
        val barWidth = (slotWidth * 0.42f).coerceAtMost(42f)

        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        listOf(0.5f, 1f).forEach { r ->
          val y = chartBottom - usableHeight * r
          drawLine(
            color = VintageColors.IvoryMuted.copy(alpha = 0.25f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
            pathEffect = dash,
          )
        }

        points.forEachIndexed { index, point ->
          val slotLeft = index * slotWidth
          val barLeft = slotLeft + (slotWidth - barWidth) / 2f

          if (index == selectedIndex) {
            drawRoundRect(
              color = VintageColors.CreamDial.copy(alpha = 0.14f),
              topLeft = Offset(slotLeft + 4f, 0f),
              size = Size(slotWidth - 8f, size.height),
              cornerRadius = CornerRadius(10f, 10f),
            )
          }

          val totalH = ((point.totalCost / maxTotal) * usableHeight).toFloat()
          val fuelH = if (point.totalCost > 0) ((point.fuelCost / maxTotal) * usableHeight).toFloat() else 0f
          val serviceH = (totalH - fuelH).coerceAtLeast(0f)

          if (fuelH > 0f) {
            drawRoundRect(
              color = VintageColors.VintageTeal,
              topLeft = Offset(barLeft, chartBottom - fuelH),
              size = Size(barWidth, fuelH),
              cornerRadius = CornerRadius(6f, 6f),
            )
          }
          if (serviceH > 0f) {
            val gap = if (fuelH > 0f) 2f else 0f
            val topY = (chartBottom - fuelH - serviceH - gap).coerceAtLeast(chartTop)
            drawRoundRect(
              color = VintageColors.AmberAccent,
              topLeft = Offset(barLeft, topY),
              size = Size(barWidth, serviceH),
              cornerRadius = CornerRadius(6f, 6f),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Row(modifier = Modifier.fillMaxWidth()) {
        points.forEachIndexed { index, point ->
          val isSel = index == selectedIndex
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .clickable { selectedIndex = index }
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = point.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (isSel) VintageColors.AmberAccent else VintageColors.IvoryMuted,
              fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }

      val focused = points.getOrNull(selectedIndex)
      if (focused != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(VintageColors.CreamDial.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${focused.fullLabel} • S:${focused.serviceCount} B:${focused.fuelCount}",
            style = MaterialTheme.typography.labelSmall,
            color = VintageColors.IvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = Formatters.rupiah(focused.totalCost),
            style = MaterialTheme.typography.labelMedium,
            color = VintageColors.AmberAccent,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun VintageLegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(7.dp).background(color, CircleShape))
    Spacer(modifier = Modifier.width(4.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = VintageColors.IvoryMuted)
  }
}
