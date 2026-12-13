package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.repository.AnalyticsCalculator
import com.example.ui.MotoLogUiState
import com.example.ui.components.MonthlyExpenseChartCard
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.util.Formatters

@Composable
fun ServiceHistoryScreen(
  uiState: MotoLogUiState,
  onAddService: () -> Unit,
  onEditService: (ServiceRecordEntity) -> Unit,
  onDeleteService: (ServiceRecordEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  var filterVehicleId by remember(uiState.activeVehicle?.id) {
    mutableLongStateOf(uiState.activeVehicle?.id ?: -1L)
  }
  var searchQuery by remember { mutableStateOf("") }

  val vehicleMap = remember(uiState.vehicles) { uiState.vehicles.associateBy { it.id } }

  val filteredRecords =
    remember(uiState.serviceRecords, filterVehicleId, searchQuery) {
      uiState.serviceRecords.filter { rec ->
        val matchesVehicle = filterVehicleId == -1L || rec.vehicleId == filterVehicleId
        val matchesSearch =
          searchQuery.isBlank() ||
            rec.categoryName.contains(searchQuery, ignoreCase = true) ||
            rec.workshop.contains(searchQuery, ignoreCase = true) ||
            rec.notes.contains(searchQuery, ignoreCase = true)
        matchesVehicle && matchesSearch
      }
    }

  val totalServiceCost = remember(filteredRecords) { filteredRecords.sumOf { it.cost } }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.serviceAccent.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Riwayat Perawatan",
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary,
            )
            Text(
              text =
                "${filteredRecords.size} catatan • Total ${Formatters.rupiah(totalServiceCost)}",
              style = MaterialTheme.typography.bodySmall,
              color = palette.serviceAccent,
            )
          }
          Button(
            onClick = onAddService,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = palette.serviceAccent,
                contentColor = palette.onPrimary,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("service_screen_add_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Servis")
          }
        }
      }
    }

    item {
      VehicleFilterChipsRow(
        vehicles = uiState.vehicles,
        selectedVehicleId = filterVehicleId,
        onSelectVehicle = { filterVehicleId = it },
      )
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari kategori servis, bengkel, atau catatan...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("service_search_input"),
      )
    }

    if (filteredRecords.isEmpty()) {
      item {
        EmptyHistoryCard(
          icon = Icons.Rounded.Build,
          title = "Belum Ada Riwayat Perawatan",
          subtitle = "Catat ganti oli, rem, servis berkala, atau penggantian suku cadang.",
          actionText = "Catat Servis Pertama",
          accent = palette.serviceAccent,
          onAction = onAddService,
        )
      }
    } else {
      items(filteredRecords, key = { it.id }) { record ->
        val vehicleName = vehicleMap[record.vehicleId]?.name ?: "Kendaraan"
        ServiceRecordCard(
          record = record,
          vehicleName = vehicleName,
          onEdit = { onEditService(record) },
          onDelete = { onDeleteService(record) },
        )
      }
    }
  }
}

@Composable
fun FuelHistoryScreen(
  uiState: MotoLogUiState,
  onAddFuel: () -> Unit,
  onEditFuel: (FuelRecordEntity) -> Unit,
  onDeleteFuel: (FuelRecordEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  var filterVehicleId by remember(uiState.activeVehicle?.id) {
    mutableLongStateOf(uiState.activeVehicle?.id ?: -1L)
  }
  var searchQuery by remember { mutableStateOf("") }

  val vehicleMap = remember(uiState.vehicles) { uiState.vehicles.associateBy { it.id } }

  val filteredRecords =
    remember(uiState.fuelRecords, filterVehicleId, searchQuery) {
      uiState.fuelRecords.filter { rec ->
        val matchesVehicle = filterVehicleId == -1L || rec.vehicleId == filterVehicleId
        val matchesSearch =
          searchQuery.isBlank() ||
            rec.fuelName.contains(searchQuery, ignoreCase = true) ||
            rec.stationName.contains(searchQuery, ignoreCase = true) ||
            rec.notes.contains(searchQuery, ignoreCase = true)
        matchesVehicle && matchesSearch
      }
    }

  val scopedServices =
    remember(uiState.serviceRecords, filterVehicleId) {
      if (filterVehicleId == -1L) uiState.serviceRecords
      else uiState.serviceRecords.filter { it.vehicleId == filterVehicleId }
    }

  val chartPoints =
    remember(scopedServices, filteredRecords) {
      AnalyticsCalculator.computeMonthlyExpenses(scopedServices, filteredRecords, monthsCount = 6)
    }

  val totalFuelCost = remember(filteredRecords) { filteredRecords.sumOf { it.totalCost } }
  val totalLiters = remember(filteredRecords) { filteredRecords.sumOf { it.liters } }
  val avgKmPerL = remember(filteredRecords) { AnalyticsCalculator.computeAverageKmPerLiter(filteredRecords) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.fuelAccent.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Pembelian BBM",
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary,
            )
            Text(
              text =
                "${Formatters.liters(totalLiters)} • ${Formatters.rupiah(totalFuelCost)}" +
                  (avgKmPerL?.let { " • ${Formatters.kmPerLiter(it)}" } ?: ""),
              style = MaterialTheme.typography.bodySmall,
              color = palette.fuelAccent,
            )
          }
          Button(
            onClick = onAddFuel,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = palette.fuelAccent,
                contentColor = palette.onSecondary,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("fuel_screen_add_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("BBM")
          }
        }
      }
    }

    item {
      VehicleFilterChipsRow(
        vehicles = uiState.vehicles,
        selectedVehicleId = filterVehicleId,
        onSelectVehicle = { filterVehicleId = it },
      )
    }

    item { MonthlyExpenseChartCard(points = chartPoints) }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari jenis BBM, SPBU, atau catatan...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("fuel_search_input"),
      )
    }

    if (filteredRecords.isEmpty()) {
      item {
        EmptyHistoryCard(
          icon = Icons.Rounded.LocalGasStation,
          title = "Belum Ada Pembelian BBM",
          subtitle = "Catat setiap pengisian bensin atau solar untuk memantau konsumsi & biaya.",
          actionText = "Catat BBM Pertama",
          accent = palette.fuelAccent,
          onAction = onAddFuel,
        )
      }
    } else {
      items(filteredRecords, key = { it.id }) { record ->
        val vehicleName = vehicleMap[record.vehicleId]?.name ?: "Kendaraan"
        FuelRecordCard(
          record = record,
          vehicleName = vehicleName,
          onEdit = { onEditFuel(record) },
          onDelete = { onDeleteFuel(record) },
        )
      }
    }
  }
}

@Composable
private fun VehicleFilterChipsRow(
  vehicles: List<VehicleEntity>,
  selectedVehicleId: Long,
  onSelectVehicle: (Long) -> Unit,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = selectedVehicleId == -1L,
      onClick = { onSelectVehicle(-1L) },
      label = { Text("Semua Kendaraan") },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = palette.primary.copy(alpha = 0.2f),
          selectedLabelColor = palette.primary,
        ),
    )
    vehicles.forEach { vehicle ->
      FilterChip(
        selected = selectedVehicleId == vehicle.id,
        onClick = { onSelectVehicle(vehicle.id) },
        label = { Text(vehicle.name) },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = palette.primary.copy(alpha = 0.2f),
            selectedLabelColor = palette.primary,
          ),
      )
    }
  }
}

@Composable
private fun ServiceRecordCard(
  record: ServiceRecordEntity,
  vehicleName: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Surface(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
    shape = RoundedCornerShape(18.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = record.categoryName,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "$vehicleName • ${Formatters.dateShort(record.dateMillis)} • ${Formatters.km(record.odometerKm)}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
          )
        }
        Text(
          text = Formatters.rupiah(record.cost),
          style = MaterialTheme.typography.titleSmall,
          color = palette.serviceAccent,
          fontWeight = FontWeight.Bold,
        )
      }

      if (record.workshop.isNotBlank() || record.notes.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            listOf(record.workshop.takeIf { it.isNotBlank() }?.let { "Bengkel: $it" }, record.notes)
              .filterNotNull()
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = palette.textMuted,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "Interval berikutnya: +${Formatters.km(record.nextIntervalKm)} / ${record.nextIntervalDays} hari",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
        )
        Row {
          IconButton(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_service_${record.id}"),
          ) {
            Icon(
              Icons.Rounded.Edit,
              contentDescription = "Ubah Servis",
              tint = palette.textMuted,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_service_${record.id}"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Hapus Servis",
              tint = palette.dangerColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FuelRecordCard(
  record: FuelRecordEntity,
  vehicleName: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Surface(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
    shape = RoundedCornerShape(18.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = record.fuelName,
              style = MaterialTheme.typography.titleMedium,
              color = palette.textPrimary,
            )
            if (record.isFullTank) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier =
                  Modifier.background(palette.fuelAccent.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "Full",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.fuelAccent,
                )
              }
            }
          }
          Text(
            text =
              "$vehicleName • ${Formatters.dateShort(record.dateMillis)} • ${Formatters.km(record.odometerKm)}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = Formatters.rupiah(record.totalCost),
            style = MaterialTheme.typography.titleSmall,
            color = palette.fuelAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${Formatters.liters(record.liters)} (${Formatters.rupiah(record.pricePerLiter)}/L)",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            listOf(record.stationName, record.notes).filter { it.isNotBlank() }.joinToString(" • "),
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Row {
          IconButton(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_fuel_${record.id}"),
          ) {
            Icon(
              Icons.Rounded.Edit,
              contentDescription = "Ubah BBM",
              tint = palette.textMuted,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_fuel_${record.id}"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Hapus BBM",
              tint = palette.dangerColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyHistoryCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  actionText: String,
  accent: androidx.compose.ui.graphics.Color,
  onAction: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
      Spacer(modifier = Modifier.height(10.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
      Spacer(modifier = Modifier.height(6.dp))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
      Spacer(modifier = Modifier.height(14.dp))
      Button(
        onClick = onAction,
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.onPrimary),
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(actionText)
      }
    }
  }
}
