package com.example.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.data.local.FuelRecordEntity
import com.example.data.local.MotoLogDatabase
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.ServiceUrgency
import com.example.ui.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
  val odometerKm: Int = 0,
  val odometerText: String = "0 km",
  val kpiTitle: String = "Estimasi Servis",
  val kpiValueText: String = "Belum ada catatan",
  val shortKpiText: String = "--",
  val kpiSubText: String = "Catat servis untuk pantau jadwal",
  val progressFraction: Float = 0f,
  val urgency: ServiceUrgency = ServiceUrgency.SAFE,
  val avgFuelText: String = "-- km/L",
  val lastServiceSummary: String = "Belum ada riwayat servis",
  val upcomingEstimates: List<WidgetEstimateRow> = emptyList(),
)

data class WidgetRawData(
  val vehicles: List<VehicleEntity> = emptyList(),
  val servicePresets: List<ServicePresetEntity> = emptyList(),
  val serviceRecords: List<ServiceRecordEntity> = emptyList(),
  val fuelRecords: List<FuelRecordEntity> = emptyList(),
  val defaultSelectedVehicleId: Long = -1L,
)

object WidgetStateLoader {

  suspend fun loadRaw(context: Context): WidgetRawData =
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      val dao = MotoLogDatabase.getInstance(appContext).motoLogDao()
      val prefsRepo = UserPreferencesRepository(appContext)
      val vehicles = dao.getAllVehiclesOnce().sortedWith(compareBy({ it.createdAt }, { it.id }))
      val prefs = prefsRepo.preferencesFlow.first()
      WidgetRawData(
        vehicles = vehicles,
        servicePresets = dao.getAllServicePresetsOnce(),
        serviceRecords = dao.getAllServiceRecordsOnce(),
        fuelRecords = dao.getAllFuelRecordsOnce(),
        defaultSelectedVehicleId = prefs.selectedVehicleId,
      )
    }

  fun observeRaw(context: Context): Flow<WidgetRawData> {
    val appContext = context.applicationContext
    val dao = MotoLogDatabase.getInstance(appContext).motoLogDao()
    val prefsRepo = UserPreferencesRepository(appContext)
    return combine(
      dao.observeVehicles(),
      dao.observeServicePresets(),
      dao.observeServiceRecords(),
      dao.observeFuelRecords(),
      prefsRepo.preferencesFlow,
    ) { vehicles, presets, services, fuels, prefs ->
      WidgetRawData(
        vehicles = vehicles.sortedWith(compareBy({ it.createdAt }, { it.id })),
        servicePresets = presets,
        serviceRecords = services,
        fuelRecords = fuels,
        defaultSelectedVehicleId = prefs.selectedVehicleId,
      )
    }
  }

  fun buildState(
    raw: WidgetRawData,
    widgetVehicleIdOverride: Long = -1L,
  ): MotoLogWidgetState {
    if (raw.vehicles.isEmpty()) {
      return MotoLogWidgetState(hasVehicle = false)
    }

    val activeVehicle =
      raw.vehicles.firstOrNull { it.id == widgetVehicleIdOverride }
        ?: raw.vehicles.firstOrNull { it.id == raw.defaultSelectedVehicleId }
        ?: raw.vehicles.first()

    val summary =
      AnalyticsCalculator.buildVehicleSummary(
        vehicle = activeVehicle,
        allServices = raw.serviceRecords,
        allFuels = raw.fuelRecords,
        presets = raw.servicePresets,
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

    val shortKpiText =
      if (urgent != null) {
        when {
          urgent.remainingKm <= 0 -> "Terlewat"
          else -> "${Formatters.km(urgent.remainingKm)}"
        }
      } else {
        "Belum ada"
      }

    return MotoLogWidgetState(
      hasVehicle = true,
      vehiclesCount = raw.vehicles.size,
      vehicleId = activeVehicle.id,
      vehicleName = activeVehicle.name,
      vehicleType = activeVehicle.type,
      plateNumber = activeVehicle.plateNumber.ifBlank { activeVehicle.brandModel },
      odometerKm = activeVehicle.currentOdometerKm,
      odometerText = Formatters.km(activeVehicle.currentOdometerKm),
      kpiTitle = kpiTitle,
      kpiValueText = kpiValueText,
      shortKpiText = shortKpiText,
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
      val appContext = context.applicationContext
      val manager = GlanceAppWidgetManager(appContext)

      val statusWidget = MotoLogGlanceWidget()
      val statusIds = manager.getGlanceIds(MotoLogGlanceWidget::class.java)
      for (glanceId in statusIds) {
        updateAppWidgetState(appContext, glanceId) { prefs ->
          prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] =
            (prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] ?: 0) + 1
        }
        statusWidget.update(appContext, glanceId)
      }

      val dialWidget = VintageDialGlanceWidget()
      val dialIds = manager.getGlanceIds(VintageDialGlanceWidget::class.java)
      for (glanceId in dialIds) {
        updateAppWidgetState(appContext, glanceId) { prefs ->
          prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] =
            (prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] ?: 0) + 1
        }
        dialWidget.update(appContext, glanceId)
      }
    }.onFailure { err ->
      Log.w("WidgetSyncManager", "Failed to update MotoLog widgets", err)
    }
  }

  fun triggerAsyncRefresh(context: Context) {
    val appContext = context.applicationContext
    syncScope.launch { refreshAll(appContext) }
  }
}
