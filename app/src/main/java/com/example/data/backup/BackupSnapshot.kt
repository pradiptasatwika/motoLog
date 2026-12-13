package com.example.data.backup

import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupSnapshot(
  val schemaVersion: Int = 1,
  val appVersion: String,
  val exportedAtMillis: Long,
  val vehicles: List<VehicleEntity>,
  val servicePresets: List<ServicePresetEntity>,
  val fuelPresets: List<FuelPresetEntity>,
  val serviceRecords: List<ServiceRecordEntity>,
  val fuelRecords: List<FuelRecordEntity>,
)

sealed interface BackupResult {
  data class Success(val fileName: String, val recordCount: Int, val timestampMillis: Long) : BackupResult

  data class Error(val message: String) : BackupResult
}
