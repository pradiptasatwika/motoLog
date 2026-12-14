package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.example.MainActivity
import com.example.data.local.MotoLogDatabase
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first

object MotoLogWidgetIntents {
  const val ACTION_OPEN_DASHBOARD = "com.example.widget.ACTION_OPEN_DASHBOARD"
  const val ACTION_ADD_FUEL = "com.example.widget.ACTION_ADD_FUEL"
  const val ACTION_ADD_SERVICE = "com.example.widget.ACTION_ADD_SERVICE"
  const val EXTRA_WIDGET_ACTION = "extra_widget_action"
  const val EXTRA_VEHICLE_ID = "extra_widget_vehicle_id"

  fun createLaunchIntent(
    context: Context,
    widgetAction: String,
    vehicleId: Long,
  ): Intent {
    return Intent(context, MainActivity::class.java).apply {
      action = widgetAction
      data = Uri.parse("motolog://widget/$widgetAction/$vehicleId")
      putExtra(EXTRA_WIDGET_ACTION, widgetAction)
      putExtra(EXTRA_VEHICLE_ID, vehicleId)
      flags =
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_SINGLE_TOP or
          Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
  }
}

class SwitchVehicleActionCallback : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val appContext = context.applicationContext
    val dao = MotoLogDatabase.getInstance(appContext).motoLogDao()
    val prefsRepo = UserPreferencesRepository(appContext)

    val vehicles =
      dao.getAllVehiclesOnce().sortedWith(compareBy({ it.createdAt }, { it.id }))
    if (vehicles.size > 1) {
      val currentId = prefsRepo.preferencesFlow.first().selectedVehicleId
      val currentIndex = vehicles.indexOfFirst { it.id == currentId }
      val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % vehicles.size
      prefsRepo.setSelectedVehicleId(vehicles[nextIndex].id)
    }

    MotoLogGlanceWidget().updateAll(appContext)
  }
}
