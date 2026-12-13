package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.components.MonthlyExpenseChartCard
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.util.Formatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InstrumentHudDashboard(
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
  val palette = LocalMotoPalette.current
  val dividerColor = palette.border.copy(alpha = 0.65f)

  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Zona 1: Kluster Utama — Dial Servis Radial (Kiri) + Odometer Besar (Kanan)
    HudHeroCluster(
      summary = summary,
      onEditVehicle = { onEditVehicle(summary.vehicle) },
      onDialClick = {
        if (summary.nextEstimates.isEmpty()) onAddService() else onShowAllEstimates()
      },
      onRegisterDialBounds = { onRegisterTutorialBounds("service_estimate", it) },
    )

    HorizontalDivider(color = dividerColor, thickness = 1.dp)

    // Zona 2: Strip Aksi Cepat Datar (tanpa card)
    HudQuickActionsStrip(
      onAddService = onAddService,
      onAddFuel = onAddFuel,
      modifier =
        Modifier.onGloballyPositioned {
          onRegisterTutorialBounds("quick_actions", it.boundsInRoot())
        },
    )

    HorizontalDivider(color = dividerColor, thickness = 1.dp)

    // Zona 3: Strip Aktivitas Terakhir 2 Kolom Terbuka (tanpa bingkai card)
    HudLastActivitiesStrip(
      summary = summary,
      onOpenServiceHistory = onOpenServiceHistory,
      onOpenFuelHistory = onOpenFuelHistory,
    )

    HorizontalDivider(color = dividerColor, thickness = 1.dp)

    // Zona 4: Grafik Pengeluaran Bulanan Borderless
    MonthlyExpenseChartCard(
      points = monthlyExpenses,
      compact = true,
      borderless = true,
      modifier =
        if (!needsFallbackScroll) Modifier.weight(1f, fill = false) else Modifier,
      onRegisterBounds = { onRegisterTutorialBounds("monthly_chart", it) },
    )
  }
}

@Composable
private fun HudHeroCluster(
  summary: VehicleSummary,
  onEditVehicle: () -> Unit,
  onDialClick: () -> Unit,
  onRegisterDialBounds: (Rect) -> Unit,
) {
  val palette = LocalMotoPalette.current
  val vehicle = summary.vehicle
  val accent = parseHexColorOrNull(vehicle.accentColorHex) ?: palette.primary
  val vehicleIcon =
    if (vehicle.type == "MOBIL") Icons.Rounded.DirectionsCar else Icons.Rounded.TwoWheeler

  val primaryEstimate = summary.nextEstimates.firstOrNull()
  val dialColor =
    when (primaryEstimate?.urgency) {
      ServiceUrgency.OVERDUE -> palette.dangerColor
      ServiceUrgency.SOON -> palette.warningColor
      ServiceUrgency.SAFE -> palette.safeColor
      null -> palette.textMuted
    }
  val urgencyLabel =
    when (primaryEstimate?.urgency) {
      ServiceUrgency.OVERDUE -> "SERVIS!"
      ServiceUrgency.SOON -> "SEGERA"
      ServiceUrgency.SAFE -> "AMAN"
      null -> "KOSONG"
    }

  val targetSweepFraction =
    primaryEstimate?.progressFraction?.coerceIn(0.06f, 1f) ?: 0f
  val animatedSweep by animateFloatAsState(
    targetValue = targetSweepFraction,
    animationSpec = tween(durationMillis = 600),
    label = "hud_service_gauge",
  )

  Row(
    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Kiri: Dial Radial Estimasi Servis
    Column(
      modifier =
        Modifier.weight(0.95f)
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.radialGradient(
              colors = listOf(dialColor.copy(alpha = 0.14f), Color.Transparent),
            )
          )
          .clickable(onClick = onDialClick)
          .minimumInteractiveComponentSize()
          .onGloballyPositioned { onRegisterDialBounds(it.boundsInRoot()) }
          .padding(vertical = 4.dp, horizontal = 4.dp)
          .testTag("hud_service_dial"),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier.size(114.dp),
        contentAlignment = Alignment.Center,
      ) {
        val trackColor = palette.border.copy(alpha = 0.7f)
        val tickColor = palette.textMuted.copy(alpha = 0.45f)

        Canvas(modifier = Modifier.size(110.dp)) {
          val strokeWidth = 10.dp.toPx()
          val inset = strokeWidth / 2f + 6.dp.toPx()
          val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
          val topLeft = Offset(inset, inset)
          val startAngle = 145f
          val maxSweep = 250f

          // Tick marks around outer perimeter
          val center = Offset(size.width / 2f, size.height / 2f)
          val outerRadius = size.minDimension / 2f - 1.dp.toPx()
          val innerRadius = outerRadius - 4.dp.toPx()
          for (step in 0..10) {
            val angleDeg = startAngle + (maxSweep * step / 10f)
            val rad = (angleDeg * PI / 180.0).toFloat()
            drawLine(
              color = tickColor,
              start =
                Offset(
                  center.x + innerRadius * cos(rad),
                  center.y + innerRadius * sin(rad),
                ),
              end =
                Offset(
                  center.x + outerRadius * cos(rad),
                  center.y + outerRadius * sin(rad),
                ),
              strokeWidth = if (step % 5 == 0) 2.2f else 1.3f,
              cap = StrokeCap.Round,
            )
          }

          // Background arc track
          drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = maxSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )

          // Active progress arc
          if (animatedSweep > 0f) {
            drawArc(
              color = dialColor,
              startAngle = startAngle,
              sweepAngle = maxSweep * animatedSweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "SERVIS",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
          )
          Text(
            text =
              if (primaryEstimate == null) "--"
              else "${(primaryEstimate.progressFraction * 100).toInt()}%",
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = urgencyLabel,
            style = MaterialTheme.typography.labelSmall,
            color = dialColor,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
          )
        }
      }

      if (primaryEstimate == null) {
        Text(
          text = "Belum ada servis",
          style = MaterialTheme.typography.labelMedium,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Ketuk untuk catat",
          style = MaterialTheme.typography.labelSmall,
          color = palette.primary,
          maxLines = 1,
        )
      } else {
        Text(
          text = primaryEstimate.categoryName,
          style = MaterialTheme.typography.labelMedium,
          color = palette.textPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
        val countHint =
          if (summary.nextEstimates.size > 1) " • Semua (${summary.nextEstimates.size})" else ""
        Text(
          text = "${Formatters.remainingKmText(primaryEstimate.remainingKm)}$countHint",
          style = MaterialTheme.typography.labelSmall,
          color = dialColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }

    VerticalDivider(
      color = palette.border.copy(alpha = 0.55f),
      thickness = 1.dp,
      modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp, horizontal = 8.dp),
    )

    // Kanan: Odometer Besar + Identitas & Metrik Telemetry
    Column(
      modifier = Modifier.weight(1.15f).padding(vertical = 2.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = vehicleIcon,
            contentDescription = vehicle.type,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Column {
            Text(
              text = vehicle.name,
              style = MaterialTheme.typography.titleSmall,
              color = palette.textPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val meta =
              listOf(vehicle.brandModel, vehicle.plateNumber)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            if (meta.isNotBlank()) {
              Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        IconButton(
          onClick = onEditVehicle,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("hud_edit_vehicle_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Ubah Kendaraan",
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "ODOMETER",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textMuted,
        letterSpacing = 1.1.sp,
      )
      Row(verticalAlignment = Alignment.Bottom) {
        Text(
          text = Formatters.km(vehicle.currentOdometerKm).removeSuffix(" km"),
          style = MaterialTheme.typography.headlineMedium,
          color = palette.textPrimary,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = "km",
          style = MaterialTheme.typography.titleSmall,
          color = accent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))
      HorizontalDivider(color = palette.border.copy(alpha = 0.5f), thickness = 1.dp)
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Konsumsi",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
          )
          Text(
            text = summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "-",
            style = MaterialTheme.typography.labelLarge,
            color = palette.fuelAccent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Bulan Ini",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
          )
          Text(
            text = Formatters.rupiahCompact(summary.thisMonthServiceCost + summary.thisMonthFuelCost),
            style = MaterialTheme.typography.labelLarge,
            color = palette.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun HudQuickActionsStrip(
  onAddService: () -> Unit,
  onAddFuel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Button(
      onClick = onAddService,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = palette.serviceAccent,
          contentColor = palette.onPrimary,
        ),
      shape = RoundedCornerShape(999.dp),
      modifier =
        Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_add_service_btn"),
    ) {
      Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Catat Servis", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    OutlinedButton(
      onClick = onAddFuel,
      border = BorderStroke(1.5.dp, palette.fuelAccent),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.fuelAccent),
      shape = RoundedCornerShape(999.dp),
      modifier =
        Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_add_fuel_btn"),
    ) {
      Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Catat BBM", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun HudLastActivitiesStrip(
  summary: VehicleSummary,
  onOpenServiceHistory: () -> Unit,
  onOpenFuelHistory: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onOpenServiceHistory)
          .minimumInteractiveComponentSize()
          .padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.EventAvailable,
          contentDescription = "Servis Terakhir",
          tint = palette.serviceAccent,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text("Servis Terakhir", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
      }
      Spacer(modifier = Modifier.height(2.dp))
      val lastService = summary.lastService
      if (lastService == null) {
        Text("Belum ada", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
      } else {
        Text(
          text = lastService.categoryName,
          style = MaterialTheme.typography.labelLarge,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${Formatters.dateShort(lastService.dateMillis)} • ${Formatters.km(lastService.odometerKm)}",
          style = MaterialTheme.typography.labelSmall,
          color = palette.serviceAccent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    VerticalDivider(
      color = palette.border.copy(alpha = 0.55f),
      thickness = 1.dp,
      modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp, horizontal = 8.dp),
    )

    Column(
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onOpenFuelHistory)
          .minimumInteractiveComponentSize()
          .padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.LocalGasStation,
          contentDescription = "BBM Terakhir",
          tint = palette.fuelAccent,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text("BBM Terakhir", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
      }
      Spacer(modifier = Modifier.height(2.dp))
      val lastFuel = summary.lastFuel
      if (lastFuel == null) {
        Text("Belum ada", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
      } else {
        Text(
          text = "${lastFuel.fuelName} (${Formatters.liters(lastFuel.liters)})",
          style = MaterialTheme.typography.labelLarge,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${Formatters.dateShort(lastFuel.dateMillis)} • ${Formatters.rupiahCompact(lastFuel.totalCost)}",
          style = MaterialTheme.typography.labelSmall,
          color = palette.fuelAccent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
