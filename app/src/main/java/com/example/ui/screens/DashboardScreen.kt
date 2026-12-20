package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VehicleEntity
import com.example.data.preferences.DashboardTemplate
import com.example.data.repository.ServiceEstimateItem
import com.example.data.repository.ServiceUrgency
import com.example.data.repository.VehicleSummary
import com.example.ui.MotoLogUiState
import com.example.ui.components.FloatingModalPortal
import com.example.ui.components.FloatingModalSurface
import com.example.ui.components.MonthlyExpenseChartCard
import com.example.ui.components.VehicleSwitcherStrip
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.util.Formatters

@Composable
fun DashboardScreen(
  uiState: MotoLogUiState,
  onSelectVehicle: (Long) -> Unit,
  onAddVehicle: () -> Unit,
  onEditVehicle: (VehicleEntity) -> Unit,
  onAddService: () -> Unit,
  onAddFuel: () -> Unit,
  onOpenServiceHistory: () -> Unit,
  onOpenFuelHistory: () -> Unit,
  onRegisterTutorialBounds: (String, Rect?) -> Unit,
  activeTutorialTargetKey: String? = null,
  modifier: Modifier = Modifier,
) {
  val summary = uiState.activeSummary
  var showAllEstimatesDialog by remember { mutableStateOf(false) }

  LaunchedEffect(summary == null) {
    if (summary == null) {
      onRegisterTutorialBounds("quick_actions", null)
      onRegisterTutorialBounds("service_estimate", null)
      onRegisterTutorialBounds("monthly_chart", null)
    } else {
      onRegisterTutorialBounds("empty_add_vehicle", null)
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val needsFallbackScroll = maxHeight < 540.dp
    val columnModifier =
      if (needsFallbackScroll) {
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)
      } else {
        Modifier.fillMaxSize().padding(bottom = 8.dp)
      }

    Column(
      modifier = columnModifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      VehicleSwitcherStrip(
        vehicles = uiState.vehicles,
        activeVehicleId = uiState.activeVehicle?.id,
        onSelectVehicle = onSelectVehicle,
        onAddVehicle = onAddVehicle,
        onRegisterBounds = { onRegisterTutorialBounds("vehicle_switcher", it) },
      )

      if (summary == null) {
        EmptyGarageHeroCard(
          onAddVehicle = onAddVehicle,
          modifier =
            Modifier.padding(horizontal = 16.dp)
              .onGloballyPositioned {
                onRegisterTutorialBounds("empty_add_vehicle", it.boundsInRoot())
              },
        )
      } else if (uiState.preferences.dashboardTemplate == DashboardTemplate.INSTRUMENT_HUD) {
        InstrumentHudDashboard(
          summary = summary,
          monthlyExpenses = uiState.monthlyExpenses,
          needsFallbackScroll = needsFallbackScroll,
          onEditVehicle = onEditVehicle,
          onAddService = onAddService,
          onAddFuel = onAddFuel,
          onShowAllEstimates = { showAllEstimatesDialog = true },
          onOpenServiceHistory = onOpenServiceHistory,
          onOpenFuelHistory = onOpenFuelHistory,
          onRegisterTutorialBounds = onRegisterTutorialBounds,
          modifier =
            if (!needsFallbackScroll) Modifier.weight(1f, fill = false) else Modifier,
        )
      } else if (uiState.preferences.dashboardTemplate == DashboardTemplate.VINTAGE_CHROME) {
        VintageChromeDashboard(
          summary = summary,
          monthlyExpenses = uiState.monthlyExpenses,
          needsFallbackScroll = needsFallbackScroll,
          onEditVehicle = onEditVehicle,
          onAddService = onAddService,
          onAddFuel = onAddFuel,
          onShowAllEstimates = { showAllEstimatesDialog = true },
          onOpenServiceHistory = onOpenServiceHistory,
          onOpenFuelHistory = onOpenFuelHistory,
          onRegisterTutorialBounds = onRegisterTutorialBounds,
          modifier =
            if (!needsFallbackScroll) Modifier.weight(1f, fill = false) else Modifier,
        )
      } else {
        when (uiState.preferences.dashboardTemplate) {
          DashboardTemplate.COCKPIT_MODERN -> {
            CockpitVehicleHeroCard(
              summary = summary,
              onEditVehicle = { onEditVehicle(summary.vehicle) },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
          DashboardTemplate.MINIMAL_COMPACT -> {
            CompactVehicleSummaryCard(
              summary = summary,
              onEditVehicle = { onEditVehicle(summary.vehicle) },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
          DashboardTemplate.BENTO_GRID -> {
            BentoVehicleGrid(
              summary = summary,
              onEditVehicle = { onEditVehicle(summary.vehicle) },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
          DashboardTemplate.INSTRUMENT_HUD,
          DashboardTemplate.VINTAGE_CHROME -> Unit
        }

        QuickActionsBar(
          onAddService = onAddService,
          onAddFuel = onAddFuel,
          modifier =
            Modifier.padding(horizontal = 16.dp)
              .onGloballyPositioned { onRegisterTutorialBounds("quick_actions", it.boundsInRoot()) },
        )

        NextServiceEstimateCard(
          estimates = summary.nextEstimates,
          onAddService = onAddService,
          onShowAllEstimates = { showAllEstimatesDialog = true },
          modifier =
            Modifier.padding(horizontal = 16.dp)
              .onGloballyPositioned {
                onRegisterTutorialBounds("service_estimate", it.boundsInRoot())
              },
        )

        LastActivitiesRow(
          summary = summary,
          onOpenServiceHistory = onOpenServiceHistory,
          onOpenFuelHistory = onOpenFuelHistory,
          modifier = Modifier.padding(horizontal = 16.dp),
        )

        MonthlyExpenseChartCard(
          points = uiState.monthlyExpenses,
          compact = true,
          modifier =
            Modifier.padding(horizontal = 16.dp).then(
              if (!needsFallbackScroll) Modifier.weight(1f, fill = false) else Modifier
            ),
          onRegisterBounds = { onRegisterTutorialBounds("monthly_chart", it) },
        )
      }
    }
  }

  if (showAllEstimatesDialog && summary != null) {
    AllServiceEstimatesDialog(
      vehicleName = summary.vehicle.name,
      estimates = summary.nextEstimates,
      onDismiss = { showAllEstimatesDialog = false },
    )
  }
}

@Composable
private fun EmptyGarageHeroCard(
  onAddVehicle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Column(
      modifier =
        Modifier.background(
            Brush.linearGradient(
              listOf(palette.primary.copy(alpha = 0.14f), palette.surface)
            )
          )
          .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(64.dp)
            .clip(CircleShape)
            .background(palette.primary.copy(alpha = 0.18f))
            .border(1.dp, palette.primary.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.TwoWheeler,
          contentDescription = "Garasi Kosong",
          tint = palette.primary,
          modifier = Modifier.size(32.dp),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "Mulai Catat Kendaraan Anda",
        style = MaterialTheme.typography.titleLarge,
        color = palette.textPrimary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text =
          "Tambahkan sepeda motor atau mobil pertama Anda untuk memantau servis, BBM, dan grafik pengeluaran.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textMuted,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onAddVehicle,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onPrimary,
          ),
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("empty_add_vehicle_btn"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Tambah Kendaraan Pertama")
      }
    }
  }
}

@Composable
private fun CockpitVehicleHeroCard(
  summary: VehicleSummary,
  onEditVehicle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  val vehicle = summary.vehicle
  val accent = parseHexColorOrNull(vehicle.accentColorHex) ?: palette.primary
  val icon = if (vehicle.type == "MOBIL") Icons.Rounded.DirectionsCar else Icons.Rounded.TwoWheeler

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier =
        Modifier.background(
            Brush.linearGradient(
              listOf(accent.copy(alpha = 0.16f), palette.surface, palette.surface)
            )
          )
          .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = vehicle.type,
              tint = accent,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = vehicle.name,
              style = MaterialTheme.typography.titleMedium,
              color = palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                listOf(vehicle.brandModel, vehicle.plateNumber)
                  .filter { it.isNotBlank() }
                  .joinToString(" • "),
              style = MaterialTheme.typography.labelSmall,
              color = palette.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          onClick = onEditVehicle,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_vehicle_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Ubah Kendaraan",
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompactStatChip(
          label = "Odometer",
          value = Formatters.km(vehicle.currentOdometerKm),
          tint = accent,
          modifier = Modifier.weight(1f),
        )
        CompactStatChip(
          label = "Konsumsi",
          value = summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "-",
          tint = palette.fuelAccent,
          modifier = Modifier.weight(1f),
        )
        CompactStatChip(
          label = "Bulan Ini",
          value = Formatters.rupiahCompact(summary.thisMonthServiceCost + summary.thisMonthFuelCost),
          tint = palette.primary,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun CompactVehicleSummaryCard(
  summary: VehicleSummary,
  onEditVehicle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  val vehicle = summary.vehicle
  val accent = parseHexColorOrNull(vehicle.accentColorHex) ?: palette.primary

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${vehicle.name} (${vehicle.plateNumber.ifBlank { vehicle.type }})",
          style = MaterialTheme.typography.titleSmall,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${Formatters.km(vehicle.currentOdometerKm)} • ${summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "-"} • Bln: ${Formatters.rupiahCompact(summary.thisMonthServiceCost + summary.thisMonthFuelCost)}",
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = onEditVehicle,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_vehicle_compact_btn"),
      ) {
        Icon(Icons.Rounded.Edit, contentDescription = "Ubah Kendaraan", tint = palette.textMuted, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun BentoVehicleGrid(
  summary: VehicleSummary,
  onEditVehicle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  val vehicle = summary.vehicle
  val accent = parseHexColorOrNull(vehicle.accentColorHex) ?: palette.primary

  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
    Surface(
      modifier = Modifier.weight(1.25f).clickable(onClick = onEditVehicle),
      shape = RoundedCornerShape(16.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = vehicle.name,
          style = MaterialTheme.typography.titleSmall,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = Formatters.km(vehicle.currentOdometerKm),
          style = MaterialTheme.typography.titleMedium,
          color = accent,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = vehicle.plateNumber.ifBlank { vehicle.brandModel },
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Surface(
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(16.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, palette.border),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Text("Bulan Ini", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        Text(
          text = Formatters.rupiahCompact(summary.thisMonthServiceCost + summary.thisMonthFuelCost),
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "Efisiensi: -",
          style = MaterialTheme.typography.labelSmall,
          color = palette.fuelAccent,
        )
      }
    }
  }
}

@Composable
private fun CompactStatChip(
  label: String,
  value: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  Column(
    modifier =
      modifier
        .background(palette.surfaceVariant.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
        .padding(horizontal = 8.dp, vertical = 6.dp)
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      color = tint,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun QuickActionsBar(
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
      shape = RoundedCornerShape(14.dp),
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
      shape = RoundedCornerShape(14.dp),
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
private fun NextServiceEstimateCard(
  estimates: List<ServiceEstimateItem>,
  onAddService: () -> Unit,
  onShowAllEstimates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  val primaryEstimate = estimates.firstOrNull()

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "Estimasi Servis",
            tint = palette.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Estimasi Servis Berikutnya",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
          )
        }
        if (estimates.size > 1) {
          Text(
            text = "Semua (${estimates.size})",
            style = MaterialTheme.typography.labelMedium,
            color = palette.primary,
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onShowAllEstimates)
                .padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      if (primaryEstimate == null) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(palette.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
              .clickable(onClick = onAddService)
              .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Belum ada catatan servis. Ketuk + untuk mulai.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
          )
          Icon(Icons.Rounded.Add, contentDescription = "Tambah Servis", tint = palette.primary)
        }
      } else {
        EstimateItemRow(item = primaryEstimate, compact = true)
      }
    }
  }
}

@Composable
private fun EstimateItemRow(item: ServiceEstimateItem, compact: Boolean) {
  val palette = LocalMotoPalette.current
  val urgencyColor =
    when (item.urgency) {
      ServiceUrgency.OVERDUE -> palette.dangerColor
      ServiceUrgency.SOON -> palette.warningColor
      ServiceUrgency.SAFE -> palette.safeColor
    }
  val badgeText =
    when (item.urgency) {
      ServiceUrgency.OVERDUE -> "Waktunya Servis"
      ServiceUrgency.SOON -> "Segera"
      ServiceUrgency.SAFE -> "Aman"
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(palette.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
        .border(1.dp, urgencyColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        .padding(horizontal = 10.dp, vertical = if (compact) 8.dp else 10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = item.categoryName,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Surface(shape = RoundedCornerShape(999.dp), color = urgencyColor.copy(alpha = 0.16f)) {
        Row(
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (item.urgency != ServiceUrgency.SAFE) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = urgencyColor,
              modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
          }
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = urgencyColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text =
        "${Formatters.remainingKmText(item.remainingKm)} • ${Formatters.remainingDaysText(item.remainingDays)} (Target ${Formatters.km(item.nextTargetKm)})",
      style = MaterialTheme.typography.labelSmall,
      color = palette.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(5.dp))
    LinearProgressIndicator(
      progress = { item.progressFraction },
      modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
      color = urgencyColor,
      trackColor = palette.border,
      strokeCap = StrokeCap.Round,
    )
  }
}

@Composable
private fun LastActivitiesRow(
  summary: VehicleSummary,
  onOpenServiceHistory: () -> Unit,
  onOpenFuelHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onOpenServiceHistory),
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, palette.border),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
        Spacer(modifier = Modifier.height(4.dp))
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
    }

    Surface(
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onOpenFuelHistory),
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, palette.border),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
        Spacer(modifier = Modifier.height(4.dp))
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
}

@Composable
private fun AllServiceEstimatesDialog(
  vehicleName: String,
  estimates: List<ServiceEstimateItem>,
  onDismiss: () -> Unit,
) {
  FloatingModalPortal(onDismissRequest = onDismiss) { closeThen ->
    FloatingModalSurface {
      val palette = LocalMotoPalette.current
      Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
        Text(
          text = "Estimasi Servis • $vehicleName",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.border)
        Spacer(modifier = Modifier.height(10.dp))
        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          estimates.forEach { item ->
            EstimateItemRow(item = item, compact = false)
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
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
