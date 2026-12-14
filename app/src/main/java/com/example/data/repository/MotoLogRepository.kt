package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.backup.BackupResult
import com.example.data.backup.LocalBackupManager
import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.MotoLogDao
import com.example.data.local.MotoLogDatabase
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.widget.WidgetSyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class MotoLogRepository(
  private val context: Context,
  private val dao: MotoLogDao,
  private val prefsRepo: UserPreferencesRepository,
) {
  private val backupManager = LocalBackupManager(context, dao)

  val vehiclesFlow: Flow<List<VehicleEntity>> = dao.observeVehicles()
  val servicePresetsFlow: Flow<List<ServicePresetEntity>> = dao.observeServicePresets()
  val fuelPresetsFlow: Flow<List<FuelPresetEntity>> = dao.observeFuelPresets()
  val serviceRecordsFlow: Flow<List<ServiceRecordEntity>> = dao.observeServiceRecords()
  val fuelRecordsFlow: Flow<List<FuelRecordEntity>> = dao.observeFuelRecords()

  suspend fun ensureDefaultPresetsSeeded() {
    if (dao.getAllServicePresetsOnce().isEmpty()) {
      dao.insertServicePresets(MotoLogDatabase.defaultServicePresets())
    }
    if (dao.getAllFuelPresetsOnce().isEmpty()) {
      dao.insertFuelPresets(MotoLogDatabase.defaultFuelPresets())
    }
  }

  suspend fun seedSampleData(force: Boolean = false): Boolean {
    val prefs = prefsRepo.preferencesFlow.first()
    val existingVehicles = dao.getAllVehiclesOnce()
    if (!force && (prefs.demoDataSeeded || existingVehicles.isNotEmpty())) {
      return false
    }

    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L

    val motorId =
      dao.insertVehicle(
        VehicleEntity(
          name = "Vario 160 Harian",
          type = "MOTOR",
          brandModel = "Honda Vario 160 ABS",
          plateNumber = "B 4821 KMT",
          year = 2024,
          currentOdometerKm = 12_450,
          accentColorHex = "#FF7A00",
          notes = "Data contoh (bisa diubah atau dihapus)",
          createdAt = now - 150L * dayMs,
        )
      )

    val carId =
      dao.insertVehicle(
        VehicleEntity(
          name = "Brio RS Urban",
          type = "MOBIL",
          brandModel = "Honda Brio RS CVT",
          plateNumber = "B 1904 MTO",
          year = 2023,
          currentOdometerKm = 28_600,
          accentColorHex = "#22D3EE",
          notes = "Data contoh (bisa diubah atau dihapus)",
          createdAt = now - 140L * dayMs,
        )
      )

    dao.insertServiceRecords(
      listOf(
        ServiceRecordEntity(
          vehicleId = motorId,
          categoryName = "Oli Mesin Motor",
          dateMillis = now - 48L * dayMs,
          odometerKm = 10_300,
          cost = 85_000.0,
          workshop = "AHASS Jaya Motor",
          notes = "Oli SPX2 + cek tekanan ban",
          nextIntervalKm = 2000,
          nextIntervalDays = 60,
        ),
        ServiceRecordEntity(
          vehicleId = motorId,
          categoryName = "Servis CVT & V-Belt",
          dateMillis = now - 95L * dayMs,
          odometerKm = 8_000,
          cost = 165_000.0,
          workshop = "AHASS Jaya Motor",
          notes = "Bersihkan puli & ganti gemuk CVT",
          nextIntervalKm = 8000,
          nextIntervalDays = 180,
        ),
        ServiceRecordEntity(
          vehicleId = motorId,
          categoryName = "Kampas Rem Motor",
          dateMillis = now - 125L * dayMs,
          odometerKm = 6_200,
          cost = 110_000.0,
          workshop = "Bengkel Mandiri",
          notes = "Kampas depan asli",
          nextIntervalKm = 10000,
          nextIntervalDays = 240,
        ),
        ServiceRecordEntity(
          vehicleId = carId,
          categoryName = "Oli Mesin Mobil",
          dateMillis = now - 110L * dayMs,
          odometerKm = 24_100,
          cost = 480_000.0,
          workshop = "Honda Nusantara",
          notes = "Oli 0W-20 + filter oli",
          nextIntervalKm = 5000,
          nextIntervalDays = 180,
        ),
        ServiceRecordEntity(
          vehicleId = carId,
          categoryName = "Spooring & Balancing",
          dateMillis = now - 150L * dayMs,
          odometerKm = 21_500,
          cost = 250_000.0,
          workshop = "Shop & Drive",
          notes = "Rotasi ban silang",
          nextIntervalKm = 10000,
          nextIntervalDays = 180,
        ),
      )
    )

    dao.insertFuelRecords(
      listOf(
        FuelRecordEntity(
          vehicleId = motorId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 3L * dayMs,
          odometerKm = 12_410,
          liters = 4.2,
          totalCost = 54_390.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina 34-129",
          notes = "Isi penuh harian",
        ),
        FuelRecordEntity(
          vehicleId = motorId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 14L * dayMs,
          odometerKm = 12_230,
          liters = 4.0,
          totalCost = 51_800.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina 34-129",
        ),
        FuelRecordEntity(
          vehicleId = motorId,
          fuelName = "Pertalite (RON 90)",
          dateMillis = now - 34L * dayMs,
          odometerKm = 12_040,
          liters = 4.5,
          totalCost = 45_000.0,
          pricePerLiter = 10_000.0,
          isFullTank = true,
          stationName = "SPBU Pasti Pas",
        ),
        FuelRecordEntity(
          vehicleId = motorId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 64L * dayMs,
          odometerKm = 11_850,
          liters = 4.1,
          totalCost = 53_095.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina",
        ),
        FuelRecordEntity(
          vehicleId = motorId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 96L * dayMs,
          odometerKm = 11_650,
          liters = 4.3,
          totalCost = 55_685.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina",
        ),
        FuelRecordEntity(
          vehicleId = carId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 5L * dayMs,
          odometerKm = 28_520,
          liters = 28.0,
          totalCost = 362_600.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina Tol",
        ),
        FuelRecordEntity(
          vehicleId = carId,
          fuelName = "Pertamax (RON 92)",
          dateMillis = now - 32L * dayMs,
          odometerKm = 28_140,
          liters = 26.5,
          totalCost = 343_175.0,
          pricePerLiter = 12_950.0,
          isFullTank = true,
          stationName = "SPBU Pertamina",
        ),
        FuelRecordEntity(
          vehicleId = carId,
          fuelName = "Shell Super (RON 92)",
          dateMillis = now - 65L * dayMs,
          odometerKm = 27_760,
          liters = 27.0,
          totalCost = 356_400.0,
          pricePerLiter = 13_200.0,
          isFullTank = true,
          stationName = "Shell Kemang",
        ),
      )
    )

    prefsRepo.setSelectedVehicleId(motorId)
    prefsRepo.setDemoDataSeeded(true)
    WidgetSyncManager.triggerAsyncRefresh(context)
    return true
  }

  private suspend fun triggerAutoBackupIfEnabled() {
    WidgetSyncManager.triggerAsyncRefresh(context)
    val prefs = prefsRepo.preferencesFlow.first()
    if (prefs.autoBackupOnInput && prefs.backupFolderUri.isNotBlank()) {
      when (val result = backupManager.exportToFolder(prefs.backupFolderUri, isAutoInput = true)) {
        is BackupResult.Success -> {
          prefsRepo.recordBackupStatus(
            timestampMillis = result.timestampMillis,
            statusText = "Auto-backup input sukses (${result.fileName})",
          )
        }
        is BackupResult.Error -> {
          prefsRepo.recordBackupStatus(
            timestampMillis = System.currentTimeMillis(),
            statusText = "Auto-backup gagal: ${result.message}",
          )
        }
      }
    }
  }

  // Vehicles
  suspend fun saveVehicle(vehicle: VehicleEntity): Long {
    val id =
      if (vehicle.id == 0L) {
        dao.insertVehicle(vehicle)
      } else {
        dao.updateVehicle(vehicle)
        vehicle.id
      }
    triggerAutoBackupIfEnabled()
    return id
  }

  suspend fun deleteVehicle(vehicle: VehicleEntity) {
    dao.deleteVehicle(vehicle)
    triggerAutoBackupIfEnabled()
  }

  // Service Presets
  suspend fun saveServicePreset(preset: ServicePresetEntity) {
    if (preset.id == 0L) {
      dao.insertServicePreset(preset.copy(isCustom = true))
    } else {
      dao.updateServicePreset(preset)
    }
    triggerAutoBackupIfEnabled()
  }

  suspend fun deleteServicePreset(preset: ServicePresetEntity) {
    dao.deleteServicePreset(preset)
    triggerAutoBackupIfEnabled()
  }

  // Fuel Presets
  suspend fun saveFuelPreset(preset: FuelPresetEntity) {
    if (preset.id == 0L) {
      dao.insertFuelPreset(preset.copy(isCustom = true))
    } else {
      dao.updateFuelPreset(preset)
    }
    triggerAutoBackupIfEnabled()
  }

  suspend fun deleteFuelPreset(preset: FuelPresetEntity) {
    dao.deleteFuelPreset(preset)
    triggerAutoBackupIfEnabled()
  }

  // Service Records
  suspend fun saveServiceRecord(record: ServiceRecordEntity) {
    val trimmedCategory = record.categoryName.trim()
    val vehicleType =
      dao.getAllVehiclesOnce().firstOrNull { it.id == record.vehicleId }?.type ?: "ALL"
    val existingPresets = dao.getAllServicePresetsOnce()

    val exactMatch =
      existingPresets.firstOrNull {
        it.name.equals(trimmedCategory, ignoreCase = true) &&
          (it.targetType == "ALL" || it.targetType == vehicleType)
      }
    val resolvedPresetId =
      when {
        exactMatch != null -> exactMatch.id
        trimmedCategory.isNotEmpty() -> {
          val otherTypeMatch =
            existingPresets.firstOrNull { it.name.equals(trimmedCategory, ignoreCase = true) }
          if (otherTypeMatch != null) {
            dao.updateServicePreset(otherTypeMatch.copy(targetType = "ALL"))
            otherTypeMatch.id
          } else {
            dao.insertServicePreset(
              ServicePresetEntity(
                name = trimmedCategory,
                targetType = vehicleType,
                intervalKm = record.nextIntervalKm.coerceAtLeast(100),
                intervalDays = record.nextIntervalDays.coerceAtLeast(7),
                iconKey = "wrench",
                isCustom = true,
              )
            )
          }
        }
        else -> record.presetId
      }

    val finalRecord =
      record.copy(
        categoryName = trimmedCategory,
        presetId = resolvedPresetId,
      )

    if (finalRecord.id == 0L) {
      dao.insertServiceRecord(finalRecord)
    } else {
      dao.updateServiceRecord(finalRecord)
    }
    dao.updateOdometerIfHigher(finalRecord.vehicleId, finalRecord.odometerKm)
    triggerAutoBackupIfEnabled()
  }

  suspend fun deleteServiceRecord(record: ServiceRecordEntity) {
    dao.deleteServiceRecord(record)
    triggerAutoBackupIfEnabled()
  }

  // Fuel Records
  suspend fun saveFuelRecord(record: FuelRecordEntity) {
    val trimmedFuel = record.fuelName.trim()
    val vehicleType =
      dao.getAllVehiclesOnce().firstOrNull { it.id == record.vehicleId }?.type ?: "ALL"
    val existingPresets = dao.getAllFuelPresetsOnce()

    val exactMatch =
      existingPresets.firstOrNull {
        it.name.equals(trimmedFuel, ignoreCase = true) &&
          (it.targetType == "ALL" || it.targetType == vehicleType)
      }
    val resolvedPresetId =
      when {
        exactMatch != null -> exactMatch.id
        trimmedFuel.isNotEmpty() -> {
          val otherTypeMatch =
            existingPresets.firstOrNull { it.name.equals(trimmedFuel, ignoreCase = true) }
          if (otherTypeMatch != null) {
            dao.updateFuelPreset(otherTypeMatch.copy(targetType = "ALL"))
            otherTypeMatch.id
          } else {
            dao.insertFuelPreset(
              FuelPresetEntity(
                name = trimmedFuel,
                targetType = vehicleType,
                defaultPricePerLiter = record.pricePerLiter.takeIf { it > 0.0 } ?: 10_000.0,
                badgeColorHex = "#3B82F6",
                isCustom = true,
              )
            )
          }
        }
        else -> record.presetId
      }

    val finalRecord =
      record.copy(
        fuelName = trimmedFuel,
        presetId = resolvedPresetId,
      )

    if (finalRecord.id == 0L) {
      dao.insertFuelRecord(finalRecord)
    } else {
      dao.updateFuelRecord(finalRecord)
    }
    dao.updateOdometerIfHigher(finalRecord.vehicleId, finalRecord.odometerKm)
    triggerAutoBackupIfEnabled()
  }

  suspend fun deleteFuelRecord(record: FuelRecordEntity) {
    dao.deleteFuelRecord(record)
    triggerAutoBackupIfEnabled()
  }

  // Backup & Restore
  suspend fun performManualBackup(folderUri: String): BackupResult {
    val result = backupManager.exportToFolder(folderUri, isAutoInput = false)
    when (result) {
      is BackupResult.Success ->
        prefsRepo.recordBackupStatus(
          result.timestampMillis,
          "Backup manual sukses: ${result.fileName}",
        )
      is BackupResult.Error ->
        prefsRepo.recordBackupStatus(
          System.currentTimeMillis(),
          "Backup manual gagal: ${result.message}",
        )
    }
    return result
  }

  suspend fun restoreBackup(fileUri: Uri): BackupResult {
    val result = backupManager.restoreFromUri(fileUri)
    if (result is BackupResult.Success) {
      ensureDefaultPresetsSeeded()
      val firstVehicleId = dao.getAllVehiclesOnce().firstOrNull()?.id ?: -1L
      prefsRepo.setSelectedVehicleId(firstVehicleId)
      prefsRepo.setDemoDataSeeded(true)
      prefsRepo.recordBackupStatus(
        result.timestampMillis,
        "${result.fileName} (${result.recordCount} item)",
      )
      WidgetSyncManager.triggerAsyncRefresh(context)
    }
    return result
  }

  suspend fun resetAllUserData() {
    dao.clearAndRestoreAll(
      vehicles = emptyList(),
      servicePresets = MotoLogDatabase.defaultServicePresets(),
      fuelPresets = MotoLogDatabase.defaultFuelPresets(),
      serviceRecords = emptyList(),
      fuelRecords = emptyList(),
    )
    prefsRepo.setSelectedVehicleId(-1L)
    WidgetSyncManager.triggerAsyncRefresh(context)
  }
}
