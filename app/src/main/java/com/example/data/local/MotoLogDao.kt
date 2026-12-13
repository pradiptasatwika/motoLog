package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MotoLogDao {
  // Reactive streams
  @Query("SELECT * FROM vehicles ORDER BY createdAt ASC, id ASC")
  fun observeVehicles(): Flow<List<VehicleEntity>>

  @Query("SELECT * FROM service_presets ORDER BY isCustom ASC, name ASC")
  fun observeServicePresets(): Flow<List<ServicePresetEntity>>

  @Query("SELECT * FROM fuel_presets ORDER BY isCustom ASC, name ASC")
  fun observeFuelPresets(): Flow<List<FuelPresetEntity>>

  @Query("SELECT * FROM service_records ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
  fun observeServiceRecords(): Flow<List<ServiceRecordEntity>>

  @Query("SELECT * FROM fuel_records ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
  fun observeFuelRecords(): Flow<List<FuelRecordEntity>>

  // One-shot reads for backup and seeding
  @Query("SELECT * FROM vehicles ORDER BY id ASC")
  suspend fun getAllVehiclesOnce(): List<VehicleEntity>

  @Query("SELECT * FROM service_presets ORDER BY id ASC")
  suspend fun getAllServicePresetsOnce(): List<ServicePresetEntity>

  @Query("SELECT * FROM fuel_presets ORDER BY id ASC")
  suspend fun getAllFuelPresetsOnce(): List<FuelPresetEntity>

  @Query("SELECT * FROM service_records ORDER BY id ASC")
  suspend fun getAllServiceRecordsOnce(): List<ServiceRecordEntity>

  @Query("SELECT * FROM fuel_records ORDER BY id ASC")
  suspend fun getAllFuelRecordsOnce(): List<FuelRecordEntity>

  // Vehicle mutations
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVehicle(vehicle: VehicleEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVehicles(vehicles: List<VehicleEntity>)

  @Update suspend fun updateVehicle(vehicle: VehicleEntity)

  @Delete suspend fun deleteVehicle(vehicle: VehicleEntity)

  @Query("UPDATE vehicles SET currentOdometerKm = :odometerKm WHERE id = :vehicleId AND currentOdometerKm < :odometerKm")
  suspend fun updateOdometerIfHigher(vehicleId: Long, odometerKm: Int)

  // Service preset mutations
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServicePreset(preset: ServicePresetEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServicePresets(presets: List<ServicePresetEntity>)

  @Update suspend fun updateServicePreset(preset: ServicePresetEntity)

  @Delete suspend fun deleteServicePreset(preset: ServicePresetEntity)

  // Fuel preset mutations
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFuelPreset(preset: FuelPresetEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFuelPresets(presets: List<FuelPresetEntity>)

  @Update suspend fun updateFuelPreset(preset: FuelPresetEntity)

  @Delete suspend fun deleteFuelPreset(preset: FuelPresetEntity)

  // Service record mutations
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServiceRecord(record: ServiceRecordEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServiceRecords(records: List<ServiceRecordEntity>)

  @Update suspend fun updateServiceRecord(record: ServiceRecordEntity)

  @Delete suspend fun deleteServiceRecord(record: ServiceRecordEntity)

  // Fuel record mutations
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFuelRecord(record: FuelRecordEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFuelRecords(records: List<FuelRecordEntity>)

  @Update suspend fun updateFuelRecord(record: FuelRecordEntity)

  @Delete suspend fun deleteFuelRecord(record: FuelRecordEntity)

  // Clear & restore
  @Query("DELETE FROM fuel_records")
  suspend fun clearFuelRecords()

  @Query("DELETE FROM service_records")
  suspend fun clearServiceRecords()

  @Query("DELETE FROM fuel_presets")
  suspend fun clearFuelPresets()

  @Query("DELETE FROM service_presets")
  suspend fun clearServicePresets()

  @Query("DELETE FROM vehicles")
  suspend fun clearVehicles()

  @Transaction
  suspend fun clearAndRestoreAll(
    vehicles: List<VehicleEntity>,
    servicePresets: List<ServicePresetEntity>,
    fuelPresets: List<FuelPresetEntity>,
    serviceRecords: List<ServiceRecordEntity>,
    fuelRecords: List<FuelRecordEntity>,
  ) {
    clearFuelRecords()
    clearServiceRecords()
    clearFuelPresets()
    clearServicePresets()
    clearVehicles()

    if (vehicles.isNotEmpty()) insertVehicles(vehicles)
    if (servicePresets.isNotEmpty()) insertServicePresets(servicePresets)
    if (fuelPresets.isNotEmpty()) insertFuelPresets(fuelPresets)
    if (serviceRecords.isNotEmpty()) insertServiceRecords(serviceRecords)
    if (fuelRecords.isNotEmpty()) insertFuelRecords(fuelRecords)
  }
}
