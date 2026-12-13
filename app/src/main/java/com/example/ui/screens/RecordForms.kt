package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.repository.AnalyticsCalculator
import com.example.ui.components.FloatingModalPortal
import com.example.ui.components.FloatingModalSurface
import com.example.ui.theme.AccentColorSwatches
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun VehicleFormDialog(
  initial: VehicleEntity?,
  onDismiss: () -> Unit,
  onSave: (VehicleEntity) -> Unit,
  onDelete: ((VehicleEntity) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var type by remember { mutableStateOf(initial?.type ?: "MOTOR") }
  var brandModel by remember { mutableStateOf(initial?.brandModel ?: "") }
  var plateNumber by remember { mutableStateOf(initial?.plateNumber ?: "") }
  var yearText by remember { mutableStateOf(initial?.year?.takeIf { it > 0 }?.toString() ?: "2024") }
  var odometerText by remember { mutableStateOf(initial?.currentOdometerKm?.toString() ?: "0") }
  var accentHex by remember { mutableStateOf(initial?.accentColorHex ?: "#FF7A00") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ImeSafeFullDialog(
    title = if (initial == null) "Tambah Kendaraan" else "Ubah Kendaraan",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      if (initial != null && onDelete != null) {
        TextButton(
          onClick = { closeThen { onDelete(initial) } },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_vehicle_form_btn"),
        ) {
          Text("Hapus", color = palette.dangerColor)
        }
        Spacer(modifier = Modifier.width(8.dp))
      }
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          if (name.isBlank()) {
            errorMsg = "Nama kendaraan wajib diisi."
            return@Button
          }
          val odo = odometerText.toIntOrNull() ?: 0
          val year = yearText.toIntOrNull() ?: 2024
          closeThen {
            onSave(
              VehicleEntity(
                id = initial?.id ?: 0L,
                name = name.trim(),
                type = type,
                brandModel = brandModel.trim(),
                plateNumber = plateNumber.trim().uppercase(Locale.getDefault()),
                year = year,
                currentOdometerKm = odo.coerceAtLeast(0),
                accentColorHex = accentHex,
                notes = notes.trim(),
                createdAt = initial?.createdAt ?: System.currentTimeMillis(),
              )
            )
          }
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onPrimary,
          ),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("save_vehicle_btn"),
      ) {
        Text("Simpan")
      }
    },
  ) {
    Text("Jenis Kendaraan", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      listOf("MOTOR" to "Sepeda Motor", "MOBIL" to "Mobil").forEach { (key, label) ->
        FilterChip(
          selected = type == key,
          onClick = { type = key },
          label = { Text(label) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.primary.copy(alpha = 0.2f),
              selectedLabelColor = palette.primary,
            ),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = name,
      onValueChange = {
        name = it
        errorMsg = null
      },
      label = { Text("Nama / Julukan *") },
      placeholder = { Text("Contoh: Vario 160 Harian / Avanza") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("vehicle_name_input"),
    )

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = brandModel,
      onValueChange = { brandModel = it },
      label = { Text("Merek & Tipe") },
      placeholder = { Text("Contoh: Honda Vario 160 ABS") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = plateNumber,
        onValueChange = { plateNumber = it },
        label = { Text("Plat Nomor") },
        placeholder = { Text("B 1234 XYZ") },
        singleLine = true,
        modifier = Modifier.weight(1.2f),
      )
      OutlinedTextField(
        value = yearText,
        onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
        label = { Text("Tahun") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(0.8f),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = odometerText,
      onValueChange = { odometerText = it.filter(Char::isDigit) },
      label = { Text("Odometer Saat Ini (km)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("vehicle_odo_input"),
    )

    Spacer(modifier = Modifier.height(12.dp))
    Text("Warna Penanda", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AccentColorSwatches.filter { it.hex.isNotBlank() }.forEach { swatch ->
        val selected = accentHex.equals(swatch.hex, ignoreCase = true)
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(swatch.color)
              .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) palette.textPrimary else palette.border,
                shape = CircleShape,
              )
              .clickable { accentHex = swatch.hex }
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Catatan") },
      maxLines = 2,
      modifier = Modifier.fillMaxWidth(),
    )

    if (errorMsg != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(text = errorMsg!!, color = palette.dangerColor, style = MaterialTheme.typography.bodySmall)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceRecordFormDialog(
  vehicles: List<VehicleEntity>,
  presets: List<ServicePresetEntity>,
  defaultVehicleId: Long,
  initial: ServiceRecordEntity?,
  onDismiss: () -> Unit,
  onSave: (ServiceRecordEntity) -> Unit,
  onDelete: ((ServiceRecordEntity) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current
  var selectedVehicleId by remember {
    mutableLongStateOf(initial?.vehicleId ?: defaultVehicleId.takeIf { it > 0L } ?: vehicles.firstOrNull()?.id ?: 0L)
  }
  val activeVehicle = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
  val relevantPresets =
    remember(presets, activeVehicle?.type) {
      AnalyticsCalculator.presetsForVehicleType(presets, activeVehicle?.type ?: "ALL")
    }

  var selectedPresetId by remember { mutableStateOf(initial?.presetId) }
  var categoryName by remember {
    mutableStateOf(initial?.categoryName ?: relevantPresets.firstOrNull()?.name ?: "")
  }
  var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
  var odometerText by remember {
    mutableStateOf((initial?.odometerKm ?: activeVehicle?.currentOdometerKm ?: 0).toString())
  }
  var costText by remember {
    mutableStateOf(initial?.cost?.takeIf { it > 0 }?.toLong()?.toString() ?: "")
  }
  var workshop by remember { mutableStateOf(initial?.workshop ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var intervalKmText by remember {
    mutableStateOf(
      (initial?.nextIntervalKm ?: relevantPresets.firstOrNull()?.intervalKm ?: 3000).toString()
    )
  }
  var intervalDaysText by remember {
    mutableStateOf(
      (initial?.nextIntervalDays ?: relevantPresets.firstOrNull()?.intervalDays ?: 90).toString()
    )
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val focusManager = LocalFocusManager.current
  var showCategoryPicker by remember { mutableStateOf(false) }
  var hasTypedCategoryQuery by remember { mutableStateOf(false) }

  ImeSafeFullDialog(
    title = if (initial == null) "Catat Perawatan / Servis" else "Ubah Catatan Servis",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      if (initial != null && onDelete != null) {
        TextButton(
          onClick = { closeThen { onDelete(initial) } },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text("Hapus", color = palette.dangerColor)
        }
        Spacer(modifier = Modifier.width(6.dp))
      }
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          if (selectedVehicleId <= 0L) {
            errorMsg = "Pilih kendaraan terlebih dahulu."
            return@Button
          }
          if (categoryName.isBlank()) {
            errorMsg = "Nama kategori servis wajib diisi."
            return@Button
          }
          closeThen {
            onSave(
              ServiceRecordEntity(
                id = initial?.id ?: 0L,
                vehicleId = selectedVehicleId,
                presetId = selectedPresetId,
                categoryName = categoryName.trim(),
                dateMillis = dateMillis,
                odometerKm = odometerText.toIntOrNull() ?: 0,
                cost = costText.toDoubleOrNull() ?: 0.0,
                workshop = workshop.trim(),
                notes = notes.trim(),
                nextIntervalKm = (intervalKmText.toIntOrNull() ?: 3000).coerceAtLeast(100),
                nextIntervalDays = (intervalDaysText.toIntOrNull() ?: 90).coerceAtLeast(7),
              )
            )
          }
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.serviceAccent,
            contentColor = palette.onPrimary,
          ),
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("save_service_btn"),
      ) {
        Text("Simpan Servis")
      }
    },
  ) {
    Text("Kendaraan", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Spacer(modifier = Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      vehicles.forEach { v ->
        FilterChip(
          selected = v.id == selectedVehicleId,
          onClick = {
            selectedVehicleId = v.id
            if (initial == null) odometerText = v.currentOdometerKm.toString()
          },
          label = { Text(v.name) },
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text("Preset Kategori Servis (Editable)", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Spacer(modifier = Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      relevantPresets.forEach { preset ->
        FilterChip(
          selected = categoryName.equals(preset.name, ignoreCase = true),
          onClick = {
            selectedPresetId = preset.id
            categoryName = preset.name
            intervalKmText = preset.intervalKm.toString()
            intervalDaysText = preset.intervalDays.toString()
            hasTypedCategoryQuery = false
            showCategoryPicker = false
            focusManager.clearFocus()
          },
          label = { Text(preset.name) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.serviceAccent.copy(alpha = 0.2f),
              selectedLabelColor = palette.serviceAccent,
            ),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = categoryName,
      onValueChange = { typed ->
        categoryName = typed
        hasTypedCategoryQuery = true
        showCategoryPicker = true
        val exact = relevantPresets.firstOrNull { it.name.equals(typed.trim(), ignoreCase = true) }
        selectedPresetId = exact?.id
        if (exact != null) {
          intervalKmText = exact.intervalKm.toString()
          intervalDaysText = exact.intervalDays.toString()
        }
        errorMsg = null
      },
      label = { Text("Kategori / Pekerjaan Servis *") },
      placeholder = { Text("Pilih daftar atau ketik kategori baru") },
      singleLine = true,
      trailingIcon = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (categoryName.isNotEmpty()) {
            IconButton(
              onClick = {
                categoryName = ""
                selectedPresetId = null
                hasTypedCategoryQuery = true
                showCategoryPicker = true
              },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hapus teks kategori",
                tint = palette.textMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          IconButton(
            onClick = {
              if (showCategoryPicker) {
                showCategoryPicker = false
              } else {
                hasTypedCategoryQuery = false
                showCategoryPicker = true
              }
            },
            modifier = Modifier.size(40.dp).testTag("toggle_service_category_dropdown"),
          ) {
            Icon(
              imageVector =
                if (showCategoryPicker) Icons.Rounded.KeyboardArrowUp
                else Icons.Rounded.KeyboardArrowDown,
              contentDescription = "Daftar kategori servis",
              tint = palette.serviceAccent,
            )
          }
        }
      },
      modifier =
        Modifier.fillMaxWidth()
          .onFocusChanged { focusState ->
            if (focusState.isFocused) {
              hasTypedCategoryQuery = false
              showCategoryPicker = true
            }
          }
          .testTag("service_category_input"),
    )

    AnimatedVisibility(visible = showCategoryPicker) {
      val trimmedQuery = categoryName.trim()
      val filteredPresets =
        if (!hasTypedCategoryQuery || trimmedQuery.isEmpty()) {
          relevantPresets
        } else {
          relevantPresets.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
        }
      val hasExactMatch =
        trimmedQuery.isNotEmpty() &&
          relevantPresets.any { it.name.equals(trimmedQuery, ignoreCase = true) }

      Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceVariant,
        border = BorderStroke(1.dp, palette.serviceAccent.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 176.dp)
              .verticalScroll(rememberScrollState()),
        ) {
          if (trimmedQuery.isNotEmpty() && !hasExactMatch) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    categoryName = trimmedQuery
                    selectedPresetId = null
                    hasTypedCategoryQuery = false
                    showCategoryPicker = false
                    focusManager.clearFocus()
                  }
                  .heightIn(min = 48.dp)
                  .background(palette.serviceAccent.copy(alpha = 0.14f))
                  .padding(horizontal = 12.dp, vertical = 8.dp)
                  .testTag("new_service_category_option"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Kategori baru",
                tint = palette.serviceAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Pakai & simpan \"$trimmedQuery\"",
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.serviceAccent,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Kategori baru otomatis disimpan ke daftar saat Simpan Servis",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
            }
            if (filteredPresets.isNotEmpty()) {
              HorizontalDivider(color = palette.border)
            }
          }

          filteredPresets.forEachIndexed { index, preset ->
            val isSelected = categoryName.equals(preset.name, ignoreCase = true)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    selectedPresetId = preset.id
                    categoryName = preset.name
                    intervalKmText = preset.intervalKm.toString()
                    intervalDaysText = preset.intervalDays.toString()
                    hasTypedCategoryQuery = false
                    showCategoryPicker = false
                    focusManager.clearFocus()
                  }
                  .heightIn(min = 48.dp)
                  .background(
                    if (isSelected) palette.serviceAccent.copy(alpha = 0.1f)
                    else Color.Transparent
                  )
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = preset.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (isSelected) palette.serviceAccent else palette.textPrimary,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
                Text(
                  text = "${Formatters.km(preset.intervalKm)} • ${preset.intervalDays} hari",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Dipilih",
                  tint = palette.serviceAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            if (index < filteredPresets.lastIndex) {
              HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = odometerText,
        onValueChange = { odometerText = it.filter(Char::isDigit) },
        label = { Text("Odometer (km)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("service_odo_input"),
      )
      OutlinedTextField(
        value = costText,
        onValueChange = { costText = it.filter(Char::isDigit) },
        label = { Text("Biaya (Rp)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("service_cost_input"),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable { showDatePicker = true },
      color = palette.surfaceVariant,
      shape = RoundedCornerShape(12.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Tanggal Servis", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(Formatters.dateShort(dateMillis), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text("Target Estimasi Servis Berikutnya", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = intervalKmText,
        onValueChange = { intervalKmText = it.filter(Char::isDigit) },
        label = { Text("Interval Jarak (km)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = intervalDaysText,
        onValueChange = { intervalDaysText = it.filter(Char::isDigit) },
        label = { Text("Interval Hari") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = workshop,
      onValueChange = { workshop = it },
      label = { Text("Nama Bengkel (Opsional)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Catatan / Merek Sparepart") },
      maxLines = 2,
      modifier = Modifier.fillMaxWidth(),
    )

    if (errorMsg != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(errorMsg!!, color = palette.dangerColor, style = MaterialTheme.typography.bodySmall)
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { dateMillis = it }
            showDatePicker = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelRecordFormDialog(
  vehicles: List<VehicleEntity>,
  presets: List<FuelPresetEntity>,
  defaultVehicleId: Long,
  initial: FuelRecordEntity?,
  onDismiss: () -> Unit,
  onSave: (FuelRecordEntity) -> Unit,
  onDelete: ((FuelRecordEntity) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current
  var selectedVehicleId by remember {
    mutableLongStateOf(initial?.vehicleId ?: defaultVehicleId.takeIf { it > 0L } ?: vehicles.firstOrNull()?.id ?: 0L)
  }
  val activeVehicle = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
  val relevantPresets =
    remember(presets, activeVehicle?.type) {
      AnalyticsCalculator.fuelPresetsForVehicleType(presets, activeVehicle?.type ?: "ALL")
    }

  var selectedPresetId by remember { mutableStateOf(initial?.presetId) }
  var fuelName by remember {
    mutableStateOf(initial?.fuelName ?: relevantPresets.firstOrNull()?.name ?: "")
  }
  var pricePerLiterText by remember {
    mutableStateOf(
      (initial?.pricePerLiter ?: relevantPresets.firstOrNull()?.defaultPricePerLiter ?: 10000.0)
        .toLong()
        .toString()
    )
  }
  var totalCostText by remember {
    mutableStateOf(initial?.totalCost?.takeIf { it > 0 }?.toLong()?.toString() ?: "")
  }
  var litersText by remember {
    mutableStateOf(
      initial?.liters?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.2f", it) } ?: ""
    )
  }
  var odometerText by remember {
    mutableStateOf((initial?.odometerKm ?: activeVehicle?.currentOdometerKm ?: 0).toString())
  }
  var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
  var isFullTank by remember { mutableStateOf(initial?.isFullTank ?: true) }
  var stationName by remember { mutableStateOf(initial?.stationName ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var showDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ImeSafeFullDialog(
    title = if (initial == null) "Catat Pembelian BBM" else "Ubah Catatan BBM",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      if (initial != null && onDelete != null) {
        TextButton(
          onClick = { closeThen { onDelete(initial) } },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text("Hapus", color = palette.dangerColor)
        }
        Spacer(modifier = Modifier.width(6.dp))
      }
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          if (selectedVehicleId <= 0L) {
            errorMsg = "Pilih kendaraan terlebih dahulu."
            return@Button
          }
          if (fuelName.isBlank()) {
            errorMsg = "Jenis BBM wajib diisi."
            return@Button
          }
          val price = pricePerLiterText.toDoubleOrNull() ?: 0.0
          val total = totalCostText.replace(",", ".").toDoubleOrNull() ?: 0.0
          val liters =
            litersText.replace(",", ".").toDoubleOrNull()
              ?: if (price > 0 && total > 0) total / price else 0.0
          if (total <= 0.0 && liters <= 0.0) {
            errorMsg = "Isi total biaya atau jumlah liter BBM."
            return@Button
          }
          val finalTotal = if (total > 0) total else liters * price
          val finalLiters = if (liters > 0) liters else if (price > 0) finalTotal / price else 0.0

          closeThen {
            onSave(
              FuelRecordEntity(
                id = initial?.id ?: 0L,
                vehicleId = selectedVehicleId,
                presetId = selectedPresetId,
                fuelName = fuelName.trim(),
                dateMillis = dateMillis,
                odometerKm = odometerText.toIntOrNull() ?: 0,
                liters = finalLiters,
                totalCost = finalTotal,
                pricePerLiter = if (price > 0) price else if (finalLiters > 0) finalTotal / finalLiters else 0.0,
                isFullTank = isFullTank,
                stationName = stationName.trim(),
                notes = notes.trim(),
              )
            )
          }
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.fuelAccent,
            contentColor = palette.onSecondary,
          ),
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("save_fuel_btn"),
      ) {
        Text("Simpan BBM")
      }
    },
  ) {
    // Baris 1: Pemilih Kendaraan (compact pill row tanpa label ekstra)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      vehicles.forEach { v ->
        FilterChip(
          selected = v.id == selectedVehicleId,
          onClick = {
            selectedVehicleId = v.id
            if (initial == null) odometerText = v.currentOdometerKm.toString()
          },
          label = { Text(v.name, maxLines = 1) },
        )
      }
    }

    // Baris 2: Preset BBM (Editable)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      relevantPresets.forEach { preset ->
        FilterChip(
          selected = fuelName.equals(preset.name, ignoreCase = true),
          onClick = {
            selectedPresetId = preset.id
            fuelName = preset.name
            val price = preset.defaultPricePerLiter
            pricePerLiterText = price.toLong().toString()
            val currentTotal = totalCostText.toDoubleOrNull()
            val currentLiters = litersText.replace(",", ".").toDoubleOrNull()
            if (currentTotal != null && currentTotal > 0 && price > 0) {
              litersText = String.format(Locale.US, "%.2f", currentTotal / price)
            } else if (currentLiters != null && currentLiters > 0 && price > 0) {
              totalCostText = kotlin.math.round(currentLiters * price).toLong().toString()
            }
          },
          label = { Text(preset.name, maxLines = 1) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.fuelAccent.copy(alpha = 0.2f),
              selectedLabelColor = palette.fuelAccent,
            ),
        )
      }
    }

    // Baris 3: Nominal Cepat Fleksibel (sekali ketuk isi total & hitung liter otomatis)
    val quickNominals = remember { listOf(20_000L, 35_000L, 50_000L, 100_000L, 150_000L, 200_000L) }
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      quickNominals.forEach { nominal ->
        val isChosen = totalCostText == nominal.toString()
        Surface(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                totalCostText = nominal.toString()
                val priceVal = pricePerLiterText.toDoubleOrNull()
                if (priceVal != null && priceVal > 0) {
                  litersText = String.format(Locale.US, "%.2f", nominal / priceVal)
                }
                errorMsg = null
              },
          shape = RoundedCornerShape(999.dp),
          color = if (isChosen) palette.primary.copy(alpha = 0.18f) else palette.surfaceVariant,
          border =
            BorderStroke(
              1.dp,
              if (isChosen) palette.primary else palette.border,
            ),
        ) {
          Text(
            text = "${nominal / 1000}rb",
            style = MaterialTheme.typography.labelSmall,
            color = if (isChosen) palette.primary else palette.textMuted,
            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    val fuelFocusManager = LocalFocusManager.current
    var showFuelPicker by remember { mutableStateOf(false) }
    var hasTypedFuelQuery by remember { mutableStateOf(false) }

    // Baris 4: Jenis BBM * | Harga / Liter
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = fuelName,
        onValueChange = { typed ->
          fuelName = typed
          hasTypedFuelQuery = true
          showFuelPicker = true
          val exact = relevantPresets.firstOrNull { it.name.equals(typed.trim(), ignoreCase = true) }
          selectedPresetId = exact?.id
          if (exact != null) {
            pricePerLiterText = exact.defaultPricePerLiter.toLong().toString()
          }
          errorMsg = null
        },
        label = { Text("Jenis BBM *") },
        singleLine = true,
        trailingIcon = {
          IconButton(
            onClick = {
              if (showFuelPicker) {
                showFuelPicker = false
              } else {
                hasTypedFuelQuery = false
                showFuelPicker = true
              }
            },
            modifier = Modifier.size(36.dp),
          ) {
            Icon(
              imageVector =
                if (showFuelPicker) Icons.Rounded.KeyboardArrowUp
                else Icons.Rounded.KeyboardArrowDown,
              contentDescription = "Daftar jenis BBM",
              tint = palette.fuelAccent,
            )
          }
        },
        modifier =
          Modifier.weight(1.25f)
            .onFocusChanged { focusState ->
              if (focusState.isFocused) {
                hasTypedFuelQuery = false
                showFuelPicker = true
              }
            }
            .testTag("fuel_name_input"),
      )
      OutlinedTextField(
        value = pricePerLiterText,
        onValueChange = { raw ->
          val clean = raw.filter(Char::isDigit)
          pricePerLiterText = clean
          val priceVal = clean.toDoubleOrNull()
          val costVal = totalCostText.toDoubleOrNull()
          val litersVal = litersText.replace(",", ".").toDoubleOrNull()
          if (priceVal != null && priceVal > 0) {
            if (costVal != null && costVal > 0) {
              litersText = String.format(Locale.US, "%.2f", costVal / priceVal)
            } else if (litersVal != null && litersVal > 0) {
              totalCostText = kotlin.math.round(litersVal * priceVal).toLong().toString()
            }
          }
        },
        label = { Text("Harga / L") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(0.85f),
      )
    }

    AnimatedVisibility(visible = showFuelPicker) {
      val trimmedQuery = fuelName.trim()
      val filteredFuels =
        if (!hasTypedFuelQuery || trimmedQuery.isEmpty()) {
          relevantPresets
        } else {
          relevantPresets.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
        }
      val hasExactFuelMatch =
        trimmedQuery.isNotEmpty() &&
          relevantPresets.any { it.name.equals(trimmedQuery, ignoreCase = true) }

      Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceVariant,
        border = BorderStroke(1.dp, palette.fuelAccent.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 156.dp)
              .verticalScroll(rememberScrollState()),
        ) {
          if (trimmedQuery.isNotEmpty() && !hasExactFuelMatch) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    fuelName = trimmedQuery
                    selectedPresetId = null
                    hasTypedFuelQuery = false
                    showFuelPicker = false
                    fuelFocusManager.clearFocus()
                  }
                  .heightIn(min = 48.dp)
                  .background(palette.fuelAccent.copy(alpha = 0.14f))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Jenis BBM baru",
                tint = palette.fuelAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Pakai & simpan \"$trimmedQuery\"",
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.fuelAccent,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Otomatis ditambahkan ke preset BBM saat Simpan",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
            }
            if (filteredFuels.isNotEmpty()) {
              HorizontalDivider(color = palette.border)
            }
          }

          filteredFuels.forEachIndexed { index, preset ->
            val isSelected = fuelName.equals(preset.name, ignoreCase = true)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    selectedPresetId = preset.id
                    fuelName = preset.name
                    val price = preset.defaultPricePerLiter
                    pricePerLiterText = price.toLong().toString()
                    val currentTotal = totalCostText.toDoubleOrNull()
                    val currentLiters = litersText.replace(",", ".").toDoubleOrNull()
                    if (currentTotal != null && currentTotal > 0 && price > 0) {
                      litersText = String.format(Locale.US, "%.2f", currentTotal / price)
                    } else if (currentLiters != null && currentLiters > 0 && price > 0) {
                      totalCostText = kotlin.math.round(currentLiters * price).toLong().toString()
                    }
                    hasTypedFuelQuery = false
                    showFuelPicker = false
                    fuelFocusManager.clearFocus()
                  }
                  .heightIn(min = 48.dp)
                  .background(
                    if (isSelected) palette.fuelAccent.copy(alpha = 0.1f)
                    else Color.Transparent
                  )
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = preset.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (isSelected) palette.fuelAccent else palette.textPrimary,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
                Text(
                  text = "${Formatters.rupiah(preset.defaultPricePerLiter)}/L",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Dipilih",
                  tint = palette.fuelAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            if (index < filteredFuels.lastIndex) {
              HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Baris 5: Total Bayar (Rp) <-> Volume (Liter) (perhitungan otomatis 2 arah)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = totalCostText,
        onValueChange = { raw ->
          val clean = raw.filter(Char::isDigit)
          totalCostText = clean
          val costVal = clean.toDoubleOrNull()
          val priceVal = pricePerLiterText.toDoubleOrNull()
          if (costVal != null && priceVal != null && priceVal > 0) {
            litersText = String.format(Locale.US, "%.2f", costVal / priceVal)
          } else if (clean.isEmpty()) {
            litersText = ""
          }
          errorMsg = null
        },
        label = { Text("Total Bayar (Rp)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1.1f).testTag("fuel_cost_input"),
      )
      OutlinedTextField(
        value = litersText,
        onValueChange = { raw ->
          val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
          litersText = filtered
          val litersVal = filtered.replace(",", ".").toDoubleOrNull()
          val priceVal = pricePerLiterText.toDoubleOrNull()
          if (litersVal != null && priceVal != null && priceVal > 0) {
            totalCostText = kotlin.math.round(litersVal * priceVal).toLong().toString()
          } else if (filtered.isEmpty()) {
            totalCostText = ""
          }
          errorMsg = null
        },
        label = { Text("Volume (L)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.weight(0.9f).testTag("fuel_liters_input"),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Baris 6: Odometer (km) | Tanggal Isi BBM
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = odometerText,
        onValueChange = { odometerText = it.filter(Char::isDigit) },
        label = { Text("Odometer (km)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("fuel_odo_input"),
      )
      Surface(
        modifier =
          Modifier.weight(1f)
            .padding(top = 6.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { showDatePicker = true },
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.border),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tanggal", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Text(
              Formatters.dateShort(dateMillis),
              style = MaterialTheme.typography.labelLarge,
              color = palette.textPrimary,
              maxLines = 1,
            )
          }
          Icon(
            Icons.Rounded.CalendarToday,
            contentDescription = "Pilih Tanggal",
            tint = palette.fuelAccent,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Baris 7: Nama SPBU (Opsional) | Catatan
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = stationName,
        onValueChange = { stationName = it },
        label = { Text("Nama SPBU") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Catatan") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Baris 8: Isi Penuh (Full Tank) ringkas 1 baris
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(palette.surfaceVariant)
          .clickable { isFullTank = !isFullTank }
          .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Isi Penuh (Full Tank)",
          style = MaterialTheme.typography.labelLarge,
          color = palette.textPrimary,
        )
        Text(
          text = "Hitung rata-rata km/L lebih akurat",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
        )
      }
      Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
    }

    if (errorMsg != null) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(errorMsg!!, color = palette.dangerColor, style = MaterialTheme.typography.bodySmall)
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { dateMillis = it }
            showDatePicker = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

/**
 * Reusable animated floating modal wrapper inside the Activity root window:
 * Receives true `WindowInsets.ime` insets so primary action buttons stay pinned right above the
 * soft keyboard while form fields scroll cleanly in the remaining viewport height.
 */
@Composable
fun ImeSafeFullDialog(
  title: String,
  onDismiss: () -> Unit,
  bottomActions: @Composable androidx.compose.foundation.layout.RowScope.(closeThen: (() -> Unit) -> Unit) -> Unit,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  val palette = LocalMotoPalette.current

  FloatingModalPortal(onDismissRequest = onDismiss) { closeThen ->
    FloatingModalSurface {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = 20.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = { closeThen(onDismiss) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = palette.textMuted)
          }
        }
        HorizontalDivider(color = palette.border)

        Column(
          modifier =
            Modifier.weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 10.dp),
          content = content,
        )

        HorizontalDivider(color = palette.border)
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          content = { bottomActions(closeThen) },
        )
      }
    }
  }
}
