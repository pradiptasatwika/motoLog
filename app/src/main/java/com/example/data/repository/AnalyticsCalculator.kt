package com.example.data.repository

import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class ServiceUrgency {
  SAFE,
  SOON,
  OVERDUE,
}

data class ServiceEstimateItem(
  val categoryName: String,
  val lastRecord: ServiceRecordEntity,
  val nextTargetKm: Int,
  val nextTargetDateMillis: Long,
  val remainingKm: Int,
  val remainingDays: Int,
  val progressFraction: Float,
  val urgency: ServiceUrgency,
)

data class MonthlyExpensePoint(
  val monthKey: String, // yyyy-MM
  val shortLabel: String, // e.g., "Des"
  val fullLabel: String, // e.g., "Des 2026"
  val serviceCost: Double,
  val fuelCost: Double,
  val fuelLiters: Double,
  val serviceCount: Int,
  val fuelCount: Int,
) {
  val totalCost: Double
    get() = serviceCost + fuelCost
}

data class VehicleSummary(
  val vehicle: VehicleEntity,
  val lastService: ServiceRecordEntity?,
  val lastFuel: FuelRecordEntity?,
  val nextEstimates: List<ServiceEstimateItem>,
  val mostUrgentEstimate: ServiceEstimateItem?,
  val averageKmPerLiter: Double?,
  val thisMonthServiceCost: Double,
  val thisMonthFuelCost: Double,
)

object AnalyticsCalculator {

  private const val MILLIS_PER_DAY = 86_400_000L

  fun computeServiceEstimates(
    vehicle: VehicleEntity,
    serviceRecords: List<ServiceRecordEntity>,
    presets: List<ServicePresetEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ServiceEstimateItem> {
    val vehicleServices = serviceRecords.filter { it.vehicleId == vehicle.id }
    if (vehicleServices.isEmpty()) return emptyList()

    // Group by category and take the latest service record per category
    val latestByCategory =
      vehicleServices
        .groupBy { it.categoryName.trim() }
        .mapValues { (_, list) ->
          list.maxWithOrNull(compareBy<ServiceRecordEntity> { it.dateMillis }.thenBy { it.odometerKm })
        }

    return latestByCategory.values
      .filterNotNull()
      .map { record ->
        val matchingPreset = presets.find { it.name.equals(record.categoryName, ignoreCase = true) }
        val intervalKm =
          if (record.nextIntervalKm > 0) record.nextIntervalKm
          else (matchingPreset?.intervalKm ?: 3000)
        val intervalDays =
          if (record.nextIntervalDays > 0) record.nextIntervalDays
          else (matchingPreset?.intervalDays ?: 90)

        val nextTargetKm = record.odometerKm + intervalKm
        val nextTargetDateMillis = record.dateMillis + (intervalDays.toLong() * MILLIS_PER_DAY)

        val remainingKm = nextTargetKm - vehicle.currentOdometerKm
        val remainingDays = ((nextTargetDateMillis - nowMillis) / MILLIS_PER_DAY).toInt()

        val kmUsedRatio =
          if (intervalKm > 0) (vehicle.currentOdometerKm - record.odometerKm).toFloat() / intervalKm
          else 0f
        val dayUsedRatio =
          if (intervalDays > 0) (nowMillis - record.dateMillis).toFloat() / (intervalDays * MILLIS_PER_DAY)
          else 0f
        val progress = max(kmUsedRatio, dayUsedRatio).coerceIn(0f, 1.3f)

        val urgency =
          when {
            remainingKm <= 0 || remainingDays <= 0 -> ServiceUrgency.OVERDUE
            remainingKm <= min(500, (intervalKm * 0.18f).toInt()) || remainingDays <= 14 ->
              ServiceUrgency.SOON
            else -> ServiceUrgency.SAFE
          }

        ServiceEstimateItem(
          categoryName = record.categoryName,
          lastRecord = record,
          nextTargetKm = nextTargetKm,
          nextTargetDateMillis = nextTargetDateMillis,
          remainingKm = remainingKm,
          remainingDays = remainingDays,
          progressFraction = progress.coerceIn(0f, 1f),
          urgency = urgency,
        )
      }
      .sortedWith(
        compareBy<ServiceEstimateItem> {
          when (it.urgency) {
            ServiceUrgency.OVERDUE -> 0
            ServiceUrgency.SOON -> 1
            ServiceUrgency.SAFE -> 2
          }
        }.thenBy { min(it.remainingKm, it.remainingDays * 50) }
      )
  }

  fun computeAverageKmPerLiter(fuelRecords: List<FuelRecordEntity>): Double? {
    if (fuelRecords.size < 2) return null
    val sorted = fuelRecords.sortedWith(compareBy<FuelRecordEntity> { it.odometerKm }.thenBy { it.dateMillis })
    val firstOdo = sorted.first().odometerKm
    val lastOdo = sorted.last().odometerKm
    val totalDistance = lastOdo - firstOdo
    if (totalDistance <= 0) return null

    // Exclude the very first fill-up liters when computing distance covered up to last fill-up
    val consumedLiters = sorted.drop(1).sumOf { it.liters }
    if (consumedLiters <= 0.0) return null
    return totalDistance / consumedLiters
  }

  fun computeMonthlyExpenses(
    serviceRecords: List<ServiceRecordEntity>,
    fuelRecords: List<FuelRecordEntity>,
    monthsCount: Int = 6,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<MonthlyExpensePoint> {
    val locale = Locale("id", "ID")
    val keyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    val shortFormat = SimpleDateFormat("MMM", locale)
    val fullFormat = SimpleDateFormat("MMM yyyy", locale)

    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    // Build chronological window of last `monthsCount` months
    val monthSlots = mutableListOf<Triple<String, String, String>>()
    cal.add(Calendar.MONTH, -(monthsCount - 1))
    repeat(monthsCount) {
      val date = cal.time
      monthSlots.add(Triple(keyFormat.format(date), shortFormat.format(date), fullFormat.format(date)))
      cal.add(Calendar.MONTH, 1)
    }

    val servicesByMonth = serviceRecords.groupBy { keyFormat.format(Date(it.dateMillis)) }
    val fuelByMonth = fuelRecords.groupBy { keyFormat.format(Date(it.dateMillis)) }

    return monthSlots.map { (key, shortLabel, fullLabel) ->
      val monthServices = servicesByMonth[key].orEmpty()
      val monthFuels = fuelByMonth[key].orEmpty()
      MonthlyExpensePoint(
        monthKey = key,
        shortLabel = shortLabel,
        fullLabel = fullLabel,
        serviceCost = monthServices.sumOf { it.cost },
        fuelCost = monthFuels.sumOf { it.totalCost },
        fuelLiters = monthFuels.sumOf { it.liters },
        serviceCount = monthServices.size,
        fuelCount = monthFuels.size,
      )
    }
  }

  fun buildVehicleSummary(
    vehicle: VehicleEntity,
    allServices: List<ServiceRecordEntity>,
    allFuels: List<FuelRecordEntity>,
    presets: List<ServicePresetEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): VehicleSummary {
    val vServices =
      allServices
        .filter { it.vehicleId == vehicle.id }
        .sortedWith(compareByDescending<ServiceRecordEntity> { it.dateMillis }.thenByDescending { it.odometerKm })
    val vFuels =
      allFuels
        .filter { it.vehicleId == vehicle.id }
        .sortedWith(compareByDescending<FuelRecordEntity> { it.dateMillis }.thenByDescending { it.odometerKm })

    val estimates = computeServiceEstimates(vehicle, vServices, presets, nowMillis)
    val currentMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))

    val thisMonthServiceCost =
      vServices
        .filter { SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.dateMillis)) == currentMonthKey }
        .sumOf { it.cost }
    val thisMonthFuelCost =
      vFuels
        .filter { SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.dateMillis)) == currentMonthKey }
        .sumOf { it.totalCost }

    return VehicleSummary(
      vehicle = vehicle,
      lastService = vServices.firstOrNull(),
      lastFuel = vFuels.firstOrNull(),
      nextEstimates = estimates,
      mostUrgentEstimate = estimates.firstOrNull(),
      averageKmPerLiter = computeAverageKmPerLiter(vFuels),
      thisMonthServiceCost = thisMonthServiceCost,
      thisMonthFuelCost = thisMonthFuelCost,
    )
  }

  fun presetsForVehicleType(
    presets: List<ServicePresetEntity>,
    vehicleType: String,
  ): List<ServicePresetEntity> {
    return presets.filter { it.targetType == "ALL" || it.targetType == vehicleType }
  }

  fun fuelPresetsForVehicleType(
    presets: List<FuelPresetEntity>,
    vehicleType: String,
  ): List<FuelPresetEntity> {
    return presets.filter { it.targetType == "ALL" || it.targetType == vehicleType }
  }
}
