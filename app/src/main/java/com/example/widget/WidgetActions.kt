package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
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

  fun createQuickInputIntent(
    context: Context,
    widgetAction: String,
    vehicleId: Long,
  ): Intent {
    return Intent(context, WidgetQuickInputActivity::class.java).apply {
      action = widgetAction
      data = Uri.parse("motolog://quickinput/$widgetAction/$vehicleId")
      putExtra(EXTRA_WIDGET_ACTION, widgetAction)
      putExtra(EXTRA_VEHICLE_ID, vehicleId)
      flags =
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
    }
  }
}

/**
 * Cycles the displayed vehicle ONLY for the tapped widget instance (stored in
 * PreferencesGlanceStateDefinition) without mutating the app's active selected vehicle.
 */
private suspend fun cycleWidgetVehicle(
  context: Context,
  glanceId: GlanceId,
) {
  val appContext = context.applicationContext
  val dao = MotoLogDatabase.getInstance(appContext).motoLogDao()
  val prefsRepo = UserPreferencesRepository(appContext)

  val vehicles =
    dao.getAllVehiclesOnce().sortedWith(compareBy({ it.createdAt }, { it.id }))
  if (vehicles.isEmpty()) return

  val currentWidgetPrefs =
    getAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId)
  val widgetOverrideId = currentWidgetPrefs[MotoLogGlanceWidget.KEY_WIDGET_VEHICLE_ID] ?: -1L
  val appSelectedId = prefsRepo.preferencesFlow.first().selectedVehicleId

  val currentlyDisplayedVehicle =
    vehicles.firstOrNull { it.id == widgetOverrideId }
      ?: vehicles.firstOrNull { it.id == appSelectedId }
      ?: vehicles.first()

  val currentIndex = vehicles.indexOfFirst { it.id == currentlyDisplayedVehicle.id }
  val nextVehicle =
    if (vehicles.size > 1) {
      val nextIndex = if (currentIndex == -1) 1 else (currentIndex + 1) % vehicles.size
      vehicles[nextIndex]
    } else {
      currentlyDisplayedVehicle
    }

  updateAppWidgetState(appContext, glanceId) { prefs ->
    prefs[MotoLogGlanceWidget.KEY_WIDGET_VEHICLE_ID] = nextVehicle.id
    prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] =
      (prefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] ?: 0) + 1
  }
}

class SwitchVehicleActionCallback : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    cycleWidgetVehicle(context, glanceId)
    MotoLogGlanceWidget().update(context.applicationContext, glanceId)
  }
}

class SwitchVintageDialVehicleActionCallback : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    cycleWidgetVehicle(context, glanceId)
    VintageDialGlanceWidget().update(context.applicationContext, glanceId)
  }
}
