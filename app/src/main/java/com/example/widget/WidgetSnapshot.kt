package com.example.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.example.data.local.MotoLogDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.ServiceUrgency
import com.example.ui.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WidgetEstimateRow(
  val categoryName: String,
  val remainingText: String,
  val progressFraction: Float,
  val urgency: ServiceUrgency,
)

data class MotoLogWidgetState(
  val hasVehicle: Boolean = false,
  val vehiclesCount: Int = 0,
  val vehicleId: Long = -1L,
  val vehicleName: String = "Belum ada kendaraan",
  val vehicleType: String = "MOTOR",
  val plateNumber: String = "Ketuk untuk mulai",
  val odometerText: String = "0 km",
  val kpiTitle: String = "Estimasi Servis",
  val kpiValueText: String = "Belum ada catatan",
  val kpiSubText: String = "Catat servis untuk pantau jadwal",
  val progressFraction: Float = 0f,
  val urgency: ServiceUrgency = ServiceUrgency.SAFE,
  val avgFuelText: String = "Belum ada data BBM",
  val lastServiceSummary: String = "Belum ada riwayat servis",
  val upcomingEstimates: List<WidgetEstimateRow> = emptyList(),
)

object WidgetStateLoader {

  suspend fun load(context: Context): MotoLogWidgetState =
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      val dao = MotoLogDatabase.getInstance(appContext).motoLogDao()
      val prefsRepo = UserPreferencesRepository(appContext)

      val vehicles = dao.getAllVehiclesOnce()
      if (vehicles.isEmpty()) {
        return@withContext MotoLogWidgetState(hasVehicle = false)
      }

      val prefs = prefsRepo.preferencesFlow.first()
      val activeVehicle =
        vehicles.firstOrNull { it.id == prefs.selectedVehicleId } ?: vehicles.first()

      val servicePresets = dao.getAllServicePresetsOnce()
      val serviceRecords = dao.getAllServiceRecordsOnce()
      val fuelRecords = dao.getAllFuelRecordsOnce()

      val summary =
        AnalyticsCalculator.buildVehicleSummary(
          vehicle = activeVehicle,
          allServices = serviceRecords,
          allFuels = fuelRecords,
          presets = servicePresets,
        )

      val urgent = summary.mostUrgentEstimate
      val kpiTitle = urgent?.categoryName ?: "Jadwal Servis"
      val kpiValueText =
        if (urgent != null) Formatters.remainingKmText(urgent.remainingKm)
        else "Belum ada jadwal"
      val kpiSubText =
        if (urgent != null) {
          val daysStr = Formatters.remainingDaysText(urgent.remainingDays)
          "$daysStr • Target ${Formatters.km(urgent.nextTargetKm)}"
        } else {
          "Ketuk + Servis untuk mulai memantau"
        }

      val avgFuelText =
        summary.averageKmPerLiter?.let { Formatters.kmPerLiter(it) } ?: "-- km/L"

      val lastServiceSummary =
        summary.lastService?.let { last ->
          "${last.categoryName} • ${Formatters.dateShort(last.dateMillis)}"
        } ?: "Belum ada riwayat servis"

      val upcomingRows =
        summary.nextEstimates.take(3).map { item ->
          WidgetEstimateRow(
            categoryName = item.categoryName,
            remainingText = Formatters.remainingKmText(item.remainingKm),
            progressFraction = item.progressFraction.coerceIn(0f, 1f),
            urgency = item.urgency,
          )
        }

      MotoLogWidgetState(
        hasVehicle = true,
        vehiclesCount = vehicles.size,
        vehicleId = activeVehicle.id,
        vehicleName = activeVehicle.name,
        vehicleType = activeVehicle.type,
        plateNumber = activeVehicle.plateNumber.ifBlank { activeVehicle.brandModel },
        odometerText = Formatters.km(activeVehicle.currentOdometerKm),
        kpiTitle = kpiTitle,
        kpiValueText = kpiValueText,
        kpiSubText = kpiSubText,
        progressFraction = urgent?.progressFraction?.coerceIn(0f, 1f) ?: 0f,
        urgency = urgent?.urgency ?: ServiceUrgency.SAFE,
        avgFuelText = avgFuelText,
        lastServiceSummary = lastServiceSummary,
        upcomingEstimates = upcomingRows,
      )
    }
}

object WidgetSyncManager {
  private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  suspend fun refreshAll(context: Context) {
    runCatching {
      MotoLogGlanceWidget().updateAll(context.applicationContext)
    }.onFailure { err ->
      Log.w("WidgetSyncManager", "Failed to update MotoLog widgets", err)
    }
  }

  fun triggerAsyncRefresh(context: Context) {
    val appContext = context.applicationContext
    syncScope.launch { refreshAll(appContext) }
  }
}
