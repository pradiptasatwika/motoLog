package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

enum class VehicleType(val label: String) {
  MOTOR("Sepeda Motor"),
  MOBIL("Mobil"),
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "vehicles")
data class VehicleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val type: String, // "MOTOR" or "MOBIL"
  val brandModel: String,
  val plateNumber: String,
  val year: Int,
  val currentOdometerKm: Int,
  val accentColorHex: String = "#FF7A00",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "service_presets")
data class ServicePresetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val targetType: String, // "MOTOR", "MOBIL", or "ALL"
  val intervalKm: Int,
  val intervalDays: Int,
  val iconKey: String = "wrench",
  val isCustom: Boolean = false,
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "fuel_presets")
data class FuelPresetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val targetType: String, // "MOTOR", "MOBIL", or "ALL"
  val defaultPricePerLiter: Double,
  val badgeColorHex: String = "#3B82F6",
  val isCustom: Boolean = false,
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "service_records",
  foreignKeys =
    [
      ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["id"],
        childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("vehicleId"), Index("dateMillis")],
)
data class ServiceRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val vehicleId: Long,
  val presetId: Long? = null,
  val categoryName: String,
  val dateMillis: Long,
  val odometerKm: Int,
  val cost: Double,
  val workshop: String = "",
  val notes: String = "",
  val nextIntervalKm: Int,
  val nextIntervalDays: Int,
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "fuel_records",
  foreignKeys =
    [
      ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["id"],
        childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("vehicleId"), Index("dateMillis")],
)
data class FuelRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val vehicleId: Long,
  val presetId: Long? = null,
  val fuelName: String,
  val dateMillis: Long,
  val odometerKm: Int,
  val liters: Double,
  val totalCost: Double,
  val pricePerLiter: Double,
  val isFullTank: Boolean = true,
  val stationName: String = "",
  val notes: String = "",
)
