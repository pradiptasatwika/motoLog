package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R
import com.example.data.repository.ServiceUrgency

class MotoLogGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = MotoLogGlanceWidget()
}

class MotoLogGlanceWidget : GlanceAppWidget() {

  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

  // SizeMode.Exact ensures One UI / Pixel / third-party launchers pass exact real dp dimensions,
  // preventing tall-narrow (2x2 / 2x3) widgets from falling back to a single-row 110x56 bucket.
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val initialRaw = WidgetStateLoader.loadRaw(context)
    val rawFlow = WidgetStateLoader.observeRaw(context)

    provideContent {
      val glancePrefs = currentState<Preferences>()
      val widgetVehicleOverrideId = glancePrefs[KEY_WIDGET_VEHICLE_ID] ?: -1L
      // Observe revision key so explicit WidgetSyncManager updates always trigger recomposition
      @Suppress("UNUSED_VARIABLE")
      val revision = glancePrefs[KEY_WIDGET_REVISION] ?: 0
      val liveRaw by rawFlow.collectAsState(initial = initialRaw)
      val state = WidgetStateLoader.buildState(liveRaw, widgetVehicleOverrideId)

      GlanceTheme {
        MotoLogWidgetContent(state = state)
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback =
      RemoteViews(context.packageName, R.layout.widget_loading_placeholder)
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    val KEY_WIDGET_VEHICLE_ID = longPreferencesKey("widget_vehicle_id")
    val KEY_WIDGET_REVISION = intPreferencesKey("widget_revision")
  }
}

@Composable
private fun MotoLogWidgetContent(state: MotoLogWidgetState) {
  val size = LocalSize.current
  val isSingleRowHeight = size.height < 100.dp
  val isNarrowWidth = size.width < 220.dp
  val isExpandedHeight = size.height >= 180.dp

  // Root container is 100% transparent so floating elements hover directly over the wallpaper
  Box(
    modifier = GlanceModifier.fillMaxSize().background(Color.Transparent),
    contentAlignment = Alignment.TopStart,
  ) {
    when {
      isSingleRowHeight -> CompactBarLayout(state = state, isWide = size.width >= 220.dp)
      isNarrowWidth ->
        CompactVerticalLayout(
          state = state,
          isVeryNarrow = size.width < 170.dp,
          isTall = size.height >= 165.dp,
          isVeryTall = size.height >= 215.dp,
        )
      else ->
        AsymmetricFloatingLayout(
          state = state,
          isCompactWidth = size.width < 275.dp,
          isExpanded = isExpandedHeight,
        )
    }
  }
}

/**
 * Standard 4x2 and Expanded 4x3+ Asymmetric Floating Elements layout.
 * Note: Clickable zones are strictly non-nested so the Swap Vehicle ActionCallback
 * is never intercepted by the parent card's launch intent on One UI / launcher RemoteViews.
 */
@Composable
private fun AsymmetricFloatingLayout(
  state: MotoLogWidgetState,
  isCompactWidth: Boolean,
  isExpanded: Boolean,
) {
  val context = LocalContext.current
  val dashboardIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD,
      vehicleId = state.vehicleId,
    )
  val addFuelIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_FUEL,
      vehicleId = state.vehicleId,
    )
  val addServiceIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_SERVICE,
      vehicleId = state.vehicleId,
    )

  val vehicleIllustration = vehicleIllustrationFor(state.vehicleType)
  val cardStartPadding = if (isCompactWidth) 46.dp else if (isExpanded) 68.dp else 64.dp
  val contentStartPadding = if (isCompactWidth) 32.dp else 38.dp
  val illustrationSize = if (isCompactWidth) 78.dp else if (isExpanded) 104.dp else 94.dp

  // Layer 1: Right Asymmetric Squircle Information Card
  Box(
    modifier =
      GlanceModifier.fillMaxSize()
        .padding(start = cardStartPadding, top = 4.dp, end = 4.dp, bottom = 28.dp),
  ) {
    Column(
      modifier =
        GlanceModifier.fillMaxSize()
          .background(ImageProvider(R.drawable.widget_card_surface))
          .padding(start = contentStartPadding, top = 12.dp, end = 12.dp, bottom = 28.dp),
      verticalAlignment = Alignment.Top,
    ) {
      // Header Row: Left title (clickable -> Dashboard) + Sibling Swap Button (non-nested!)
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier =
            GlanceModifier.defaultWeight()
              .clickable(actionStartActivity(dashboardIntent)),
        ) {
          Text(
            text = state.vehicleName,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_primary),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 2,
          )
          Text(
            text =
              if (state.hasVehicle) "${state.plateNumber} • ${state.odometerText}"
              else state.plateNumber,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_secondary),
                fontSize = 11.sp,
              ),
            maxLines = 1,
          )
        }

        if (state.vehiclesCount > 1) {
          Spacer(modifier = GlanceModifier.width(6.dp))
          SwitchVehiclePillButton(sizeDp = 38)
        }
      }

      // Clickable Body Area -> Dashboard
      Column(
        modifier =
          GlanceModifier.fillMaxWidth()
            .defaultWeight()
            .clickable(actionStartActivity(dashboardIntent)),
        verticalAlignment = Alignment.Top,
      ) {
        Spacer(modifier = GlanceModifier.height(8.dp))

        // Main KPI: Urgent service remaining km + adaptive badge + progress bar
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = state.kpiTitle,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_secondary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
          )
          Spacer(modifier = GlanceModifier.width(6.dp))
          StatusBadgePill(text = state.kpiValueText, urgency = state.urgency)
        }

        Spacer(modifier = GlanceModifier.height(5.dp))

        LinearProgressIndicator(
          progress = state.progressFraction,
          modifier = GlanceModifier.fillMaxWidth().height(6.dp),
          color = ColorProvider(statusColorFor(state.urgency)),
          backgroundColor = ColorProvider(R.color.widget_track_bg),
        )

        Spacer(modifier = GlanceModifier.height(7.dp))

        // Secondary Data Row: Avg Fuel Consumption & Target
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "BBM ${state.avgFuelText}",
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_primary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              ),
            maxLines = 1,
          )
          Spacer(modifier = GlanceModifier.width(8.dp))
          Text(
            text = "• ${state.kpiSubText}",
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_secondary),
                fontSize = 10.sp,
              ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
          )
        }

        // Expanded 4x3+ Panel: Last service & upcoming service estimates list
        if (isExpanded) {
          Spacer(modifier = GlanceModifier.height(10.dp))
          Box(
            modifier =
              GlanceModifier.fillMaxWidth()
                .background(ImageProvider(R.drawable.widget_switch_pill))
                .padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Text(
              text = "Servis terakhir: ${state.lastServiceSummary}",
              style =
                TextStyle(
                  color = ColorProvider(R.color.widget_text_secondary),
                  fontSize = 11.sp,
                ),
              maxLines = 1,
            )
          }

          if (state.upcomingEstimates.isNotEmpty()) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            state.upcomingEstimates.forEach { est ->
              Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = est.categoryName,
                  style =
                    TextStyle(
                      color = ColorProvider(R.color.widget_text_primary),
                      fontSize = 11.sp,
                    ),
                  maxLines = 1,
                  modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                  text = est.remainingText,
                  style =
                    TextStyle(
                      color = ColorProvider(statusColorFor(est.urgency)),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }

  // Layer 2: Left Overlapping 3/4 Vehicle Illustration
  Box(
    modifier = GlanceModifier.fillMaxHeight().padding(start = 0.dp, bottom = 28.dp),
    contentAlignment = Alignment.CenterStart,
  ) {
    Image(
      provider = ImageProvider(vehicleIllustration),
      contentDescription = context.getString(R.string.cd_widget_vehicle_illustration),
      contentScale = ContentScale.Fit,
      modifier =
        GlanceModifier.size(illustrationSize)
          .clickable(actionStartActivity(dashboardIntent)),
    )
  }

  // Layer 3: Enlarged Protruding Bottom Floating Action Pills
  Box(
    modifier = GlanceModifier.fillMaxSize().padding(start = cardStartPadding + 10.dp, end = 10.dp),
    contentAlignment = Alignment.BottomEnd,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalAlignment = Alignment.End,
    ) {
      FloatingActionPill(
        label = "+ BBM",
        iconRes = R.drawable.ic_widget_fuel,
        backgroundRes = R.drawable.widget_pill_fuel,
        contentColorRes = R.color.widget_pill_fuel_fg,
        onClick = actionStartActivity(addFuelIntent),
        compact = isCompactWidth,
      )
      Spacer(modifier = GlanceModifier.width(if (isCompactWidth) 8.dp else 12.dp))
      FloatingActionPill(
        label = "+ Servis",
        iconRes = R.drawable.ic_widget_service,
        backgroundRes = R.drawable.widget_pill_service,
        contentColorRes = R.color.widget_pill_service_fg,
        onClick = actionStartActivity(addServiceIntent),
        compact = isCompactWidth,
      )
    }
  }
}

/**
 * Compact square / tall-narrow layout (e.g. 2x2 or 2x3 on One UI Home).
 * Displays full compact KPI, progress bar, BBM average, odometer/last service (when tall),
 * independent vehicle switcher, overlapping top-left vehicle illustration, and +BBM / +Servis pills.
 */
@Composable
private fun CompactVerticalLayout(
  state: MotoLogWidgetState,
  isVeryNarrow: Boolean,
  isTall: Boolean,
  isVeryTall: Boolean,
) {
  val context = LocalContext.current
  val dashboardIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD,
      vehicleId = state.vehicleId,
    )
  val addFuelIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_FUEL,
      vehicleId = state.vehicleId,
    )
  val addServiceIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_SERVICE,
      vehicleId = state.vehicleId,
    )

  val vehicleIllustration = vehicleIllustrationFor(state.vehicleType)
  val illustrationSize = if (isVeryNarrow) 54.dp else 62.dp

  Box(modifier = GlanceModifier.fillMaxSize()) {
    // Layer 1: Asymmetric Floating Card filling vertical space cleanly
    Box(
      modifier =
        GlanceModifier.fillMaxSize()
          .padding(start = 12.dp, top = 14.dp, end = 4.dp, bottom = 26.dp),
    ) {
      Column(
        modifier =
          GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .padding(start = 12.dp, top = 10.dp, end = 10.dp, bottom = 26.dp),
        verticalAlignment = Alignment.Top,
      ) {
        // Header Row (shifted right to clear the top-left overlapping vehicle illustration)
        Row(
          modifier = GlanceModifier.fillMaxWidth().padding(start = if (isVeryNarrow) 34.dp else 40.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier =
              GlanceModifier.defaultWeight()
                .clickable(actionStartActivity(dashboardIntent)),
          ) {
            Text(
              text = state.vehicleName,
              style =
                TextStyle(
                  color = ColorProvider(R.color.widget_text_primary),
                  fontSize = if (isVeryNarrow) 12.sp else 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 2,
            )
            Text(
              text = state.plateNumber,
              style =
                TextStyle(
                  color = ColorProvider(R.color.widget_text_secondary),
                  fontSize = 10.sp,
                ),
              maxLines = 1,
            )
          }
          if (state.vehiclesCount > 1) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            SwitchVehiclePillButton(sizeDp = 34)
          }
        }

        // Clickable KPI + Fuel + Extra Info section (non-nested with Swap button!)
        Column(
          modifier =
            GlanceModifier.fillMaxWidth()
              .defaultWeight()
              .clickable(actionStartActivity(dashboardIntent)),
          verticalAlignment = Alignment.Top,
        ) {
          Spacer(modifier = GlanceModifier.height(6.dp))

          Text(
            text = state.kpiTitle,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_secondary),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
              ),
            maxLines = 1,
          )
          Spacer(modifier = GlanceModifier.height(3.dp))
          StatusBadgePill(text = state.kpiValueText, urgency = state.urgency)

          Spacer(modifier = GlanceModifier.height(5.dp))
          LinearProgressIndicator(
            progress = state.progressFraction,
            modifier = GlanceModifier.fillMaxWidth().height(5.dp),
            color = ColorProvider(statusColorFor(state.urgency)),
            backgroundColor = ColorProvider(R.color.widget_track_bg),
          )

          Spacer(modifier = GlanceModifier.height(6.dp))
          Text(
            text = "BBM ${state.avgFuelText}",
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_primary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              ),
            maxLines = 1,
          )

          if (isTall) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
              text = "Odo ${state.odometerText}",
              style =
                TextStyle(
                  color = ColorProvider(R.color.widget_text_secondary),
                  fontSize = 10.sp,
                ),
              maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Box(
              modifier =
                GlanceModifier.fillMaxWidth()
                  .background(ImageProvider(R.drawable.widget_switch_pill))
                  .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Text(
                text = state.lastServiceSummary,
                style =
                  TextStyle(
                    color = ColorProvider(R.color.widget_text_secondary),
                    fontSize = 10.sp,
                  ),
                maxLines = 1,
              )
            }
          }

          if (isVeryTall && state.upcomingEstimates.size > 1) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            state.upcomingEstimates.drop(1).take(2).forEach { est ->
              Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = est.categoryName,
                  style =
                    TextStyle(
                      color = ColorProvider(R.color.widget_text_primary),
                      fontSize = 10.sp,
                    ),
                  maxLines = 1,
                  modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                  text = est.remainingText,
                  style =
                    TextStyle(
                      color = ColorProvider(statusColorFor(est.urgency)),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // Layer 2: Overlapping Top-Left 3/4 Vehicle Illustration
    Box(
      modifier = GlanceModifier.fillMaxSize().padding(start = 0.dp, top = 0.dp),
      contentAlignment = Alignment.TopStart,
    ) {
      Image(
        provider = ImageProvider(vehicleIllustration),
        contentDescription = context.getString(R.string.cd_widget_vehicle_illustration),
        contentScale = ContentScale.Fit,
        modifier =
          GlanceModifier.size(illustrationSize)
            .clickable(actionStartActivity(dashboardIntent)),
      )
    }

    // Layer 3: Protruding Bottom Floating Action Pills (>= 48dp touch height)
    Box(
      modifier = GlanceModifier.fillMaxSize().padding(start = 14.dp, end = 6.dp),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        FloatingActionPill(
          label = if (isVeryNarrow) "BBM" else "+BBM",
          iconRes = R.drawable.ic_widget_fuel,
          backgroundRes = R.drawable.widget_pill_fuel,
          contentColorRes = R.color.widget_pill_fuel_fg,
          onClick = actionStartActivity(addFuelIntent),
          compact = true,
          modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        FloatingActionPill(
          label = if (isVeryNarrow) "Srv" else "+Srv",
          iconRes = R.drawable.ic_widget_service,
          backgroundRes = R.drawable.widget_pill_service,
          contentColorRes = R.color.widget_pill_service_fg,
          onClick = actionStartActivity(addServiceIntent),
          compact = true,
          modifier = GlanceModifier.defaultWeight(),
        )
      }
    }
  }
}

/**
 * Single-row compact strip layout (height < 100dp, e.g. 2x1, 3x1, 4x1).
 */
@Composable
private fun CompactBarLayout(
  state: MotoLogWidgetState,
  isWide: Boolean,
) {
  val context = LocalContext.current
  val dashboardIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD,
      vehicleId = state.vehicleId,
    )
  val addFuelIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_FUEL,
      vehicleId = state.vehicleId,
    )
  val addServiceIntent =
    MotoLogWidgetIntents.createQuickInputIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_SERVICE,
      vehicleId = state.vehicleId,
    )
  val vehicleIllustration = vehicleIllustrationFor(state.vehicleType)

  Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
    Box(
      modifier = GlanceModifier.fillMaxSize().padding(start = 24.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
    ) {
      Row(
        modifier =
          GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .padding(start = 28.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier =
            GlanceModifier.defaultWeight()
              .clickable(actionStartActivity(dashboardIntent)),
        ) {
          Text(
            text = state.vehicleName,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_primary),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
          Text(
            text =
              if (isWide) "${state.kpiValueText} • ${state.avgFuelText}"
              else state.kpiValueText,
            style =
              TextStyle(
                color = ColorProvider(statusColorFor(state.urgency)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }

        if (isWide) {
          Spacer(modifier = GlanceModifier.width(6.dp))
          Box(
            modifier =
              GlanceModifier.size(44.dp)
                .background(ImageProvider(R.drawable.widget_pill_fuel))
                .clickable(actionStartActivity(addFuelIntent)),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              provider = ImageProvider(R.drawable.ic_widget_fuel),
              contentDescription = "+ BBM",
              colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_pill_fuel_fg)),
              modifier = GlanceModifier.size(19.dp),
            )
          }
          Spacer(modifier = GlanceModifier.width(6.dp))
          Box(
            modifier =
              GlanceModifier.size(44.dp)
                .background(ImageProvider(R.drawable.widget_pill_service))
                .clickable(actionStartActivity(addServiceIntent)),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              provider = ImageProvider(R.drawable.ic_widget_service),
              contentDescription = "+ Servis",
              colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_pill_service_fg)),
              modifier = GlanceModifier.size(19.dp),
            )
          }
        }

        if (state.vehiclesCount > 1) {
          Spacer(modifier = GlanceModifier.width(6.dp))
          SwitchVehiclePillButton(sizeDp = 36)
        }
      }
    }

    Image(
      provider = ImageProvider(vehicleIllustration),
      contentDescription = context.getString(R.string.cd_widget_vehicle_illustration),
      modifier = GlanceModifier.size(50.dp).clickable(actionStartActivity(dashboardIntent)),
    )
  }
}

@Composable
private fun SwitchVehiclePillButton(sizeDp: Int) {
  val context = LocalContext.current
  Box(
    modifier =
      GlanceModifier.size(sizeDp.dp)
        .background(ImageProvider(R.drawable.widget_switch_pill))
        .clickable(actionRunCallback<SwitchVehicleActionCallback>()),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      provider = ImageProvider(R.drawable.ic_widget_swap),
      contentDescription = context.getString(R.string.cd_widget_switch_vehicle),
      colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_text_primary)),
      modifier = GlanceModifier.size(16.dp),
    )
  }
}

@Composable
private fun StatusBadgePill(
  text: String,
  urgency: ServiceUrgency,
) {
  Box(
    modifier =
      GlanceModifier.background(ImageProvider(badgeDrawableFor(urgency)))
        .padding(horizontal = 8.dp, vertical = 2.dp),
  ) {
    Text(
      text = text,
      style =
        TextStyle(
          color = ColorProvider(statusColorFor(urgency)),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
        ),
      maxLines = 1,
    )
  }
}

@Composable
private fun FloatingActionPill(
  label: String,
  iconRes: Int,
  backgroundRes: Int,
  contentColorRes: Int,
  onClick: Action,
  compact: Boolean = false,
  modifier: GlanceModifier = GlanceModifier,
) {
  Row(
    modifier =
      modifier
        .height(if (compact) 50.dp else 54.dp)
        .background(ImageProvider(backgroundRes))
        .clickable(onClick)
        .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Image(
      provider = ImageProvider(iconRes),
      contentDescription = label,
      colorFilter = ColorFilter.tint(ColorProvider(contentColorRes)),
      modifier = GlanceModifier.size(if (compact) 17.dp else 19.dp),
    )
    Spacer(modifier = GlanceModifier.width(5.dp))
    Text(
      text = label,
      style =
        TextStyle(
          color = ColorProvider(contentColorRes),
          fontSize = if (compact) 12.sp else 14.sp,
          fontWeight = FontWeight.Bold,
        ),
      maxLines = 1,
    )
  }
}

private fun vehicleIllustrationFor(vehicleType: String): Int =
  if (vehicleType.equals("MOBIL", ignoreCase = true)) {
    R.drawable.ic_vehicle_car
  } else {
    R.drawable.ic_vehicle_motorcycle
  }

private fun statusColorFor(urgency: ServiceUrgency): Int =
  when (urgency) {
    ServiceUrgency.SAFE -> R.color.widget_status_safe
    ServiceUrgency.SOON -> R.color.widget_status_soon
    ServiceUrgency.OVERDUE -> R.color.widget_status_overdue
  }

private fun badgeDrawableFor(urgency: ServiceUrgency): Int =
  when (urgency) {
    ServiceUrgency.SAFE -> R.drawable.widget_badge_safe
    ServiceUrgency.SOON -> R.drawable.widget_badge_soon
    ServiceUrgency.OVERDUE -> R.drawable.widget_badge_overdue
  }
