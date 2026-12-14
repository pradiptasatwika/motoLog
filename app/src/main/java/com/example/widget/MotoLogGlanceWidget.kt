package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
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

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetStateLoader.load(context)
    provideContent {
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
    private val COMPACT_TINY = DpSize(110.dp, 56.dp)
    private val COMPACT_NARROW = DpSize(180.dp, 108.dp)
    private val STANDARD_4X2 = DpSize(250.dp, 110.dp)
    private val TALL_4X2 = DpSize(250.dp, 148.dp)
    private val EXPANDED_4X3 = DpSize(250.dp, 196.dp)

    private val RESPONSIVE_BUCKETS =
      setOf(
        COMPACT_TINY,
        COMPACT_NARROW,
        STANDARD_4X2,
        TALL_4X2,
        EXPANDED_4X3,
      )
  }
}

@Composable
private fun MotoLogWidgetContent(state: MotoLogWidgetState) {
  val size = LocalSize.current
  val isUltraCompactHeight = size.height < 96.dp
  val isNarrow = size.width < 220.dp
  val isExpanded = size.height >= 180.dp && size.width >= 220.dp

  // Root container MUST be 100% transparent so floating elements sit directly over wallpaper
  Box(
    modifier = GlanceModifier.fillMaxSize().background(Color.Transparent),
    contentAlignment = Alignment.TopStart,
  ) {
    when {
      isUltraCompactHeight -> CompactBarLayout(state = state)
      isNarrow -> NarrowFloatingLayout(state = state)
      else -> AsymmetricFloatingLayout(state = state, isExpanded = isExpanded)
    }
  }
}

@Composable
private fun AsymmetricFloatingLayout(
  state: MotoLogWidgetState,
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
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_FUEL,
      vehicleId = state.vehicleId,
    )
  val addServiceIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_SERVICE,
      vehicleId = state.vehicleId,
    )

  val vehicleIllustration =
    if (state.vehicleType.equals("MOBIL", ignoreCase = true)) {
      R.drawable.ic_vehicle_car
    } else {
      R.drawable.ic_vehicle_motorcycle
    }

  val cardStartPadding = if (isExpanded) 68.dp else 64.dp
  val illustrationSize = if (isExpanded) 104.dp else 94.dp

  // Layer 1: Right ~72% Asymmetric Squircle Information Card
  Box(
    modifier =
      GlanceModifier.fillMaxSize()
        .padding(start = cardStartPadding, top = 4.dp, end = 4.dp, bottom = 22.dp),
  ) {
    Column(
      modifier =
        GlanceModifier.fillMaxSize()
          .background(ImageProvider(R.drawable.widget_card_surface))
          .clickable(actionStartActivity(dashboardIntent))
          .padding(start = 38.dp, top = 12.dp, end = 14.dp, bottom = 26.dp),
      verticalAlignment = Alignment.Top,
    ) {
      // Header: Vehicle name + plate & fast switcher
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = state.vehicleName,
            style =
              TextStyle(
                color = ColorProvider(R.color.widget_text_primary),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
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
          Box(
            modifier =
              GlanceModifier.size(34.dp)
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
      }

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
        Box(
          modifier =
            GlanceModifier.background(ImageProvider(badgeDrawableFor(state.urgency)))
              .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
          Text(
            text = state.kpiValueText,
            style =
              TextStyle(
                color = ColorProvider(statusColorFor(state.urgency)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
      }

      Spacer(modifier = GlanceModifier.height(5.dp))

      LinearProgressIndicator(
        progress = state.progressFraction,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
        color = ColorProvider(statusColorFor(state.urgency)),
        backgroundColor = ColorProvider(R.color.widget_track_bg),
      )

      Spacer(modifier = GlanceModifier.height(7.dp))

      // Secondary Data Row: Avg Fuel Consumption & Last Service/Target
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

      // Expanded 4x3+ Panel: Odometer, last service, and upcoming service estimates list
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

  // Layer 2: Left Overlapping 3/4 Vehicle Illustration (crossing card's left edge)
  Box(
    modifier = GlanceModifier.fillMaxHeight().padding(start = 0.dp, bottom = 22.dp),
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

  // Layer 3: Protruding Bottom Floating Action Pills (>= 48dp touch height)
  Box(
    modifier = GlanceModifier.fillMaxSize().padding(start = 84.dp, end = 14.dp, bottom = 0.dp),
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
      )
      Spacer(modifier = GlanceModifier.width(10.dp))
      FloatingActionPill(
        label = "+ Servis",
        iconRes = R.drawable.ic_widget_service,
        backgroundRes = R.drawable.widget_pill_service,
        contentColorRes = R.color.widget_pill_service_fg,
        onClick = actionStartActivity(addServiceIntent),
      )
    }
  }
}

@Composable
private fun NarrowFloatingLayout(state: MotoLogWidgetState) {
  val context = LocalContext.current
  val dashboardIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD,
      vehicleId = state.vehicleId,
    )
  val addFuelIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_FUEL,
      vehicleId = state.vehicleId,
    )
  val addServiceIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_ADD_SERVICE,
      vehicleId = state.vehicleId,
    )
  val vehicleIllustration =
    if (state.vehicleType.equals("MOBIL", ignoreCase = true)) {
      R.drawable.ic_vehicle_car
    } else {
      R.drawable.ic_vehicle_motorcycle
    }

  Box(modifier = GlanceModifier.fillMaxSize()) {
    Box(
      modifier = GlanceModifier.fillMaxSize().padding(start = 36.dp, top = 4.dp, end = 4.dp, bottom = 22.dp),
    ) {
      Column(
        modifier =
          GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .clickable(actionStartActivity(dashboardIntent))
            .padding(start = 28.dp, top = 10.dp, end = 10.dp, bottom = 22.dp),
      ) {
        Text(
          text = state.vehicleName,
          style =
            TextStyle(
              color = ColorProvider(R.color.widget_text_primary),
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
        Text(
          text = state.kpiValueText,
          style =
            TextStyle(
              color = ColorProvider(statusColorFor(state.urgency)),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        LinearProgressIndicator(
          progress = state.progressFraction,
          modifier = GlanceModifier.fillMaxWidth().height(5.dp),
          color = ColorProvider(statusColorFor(state.urgency)),
          backgroundColor = ColorProvider(R.color.widget_track_bg),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
          text = "BBM ${state.avgFuelText}",
          style =
            TextStyle(
              color = ColorProvider(R.color.widget_text_secondary),
              fontSize = 10.sp,
            ),
          maxLines = 1,
        )
      }
    }

    Box(
      modifier = GlanceModifier.fillMaxHeight().padding(bottom = 22.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Image(
        provider = ImageProvider(vehicleIllustration),
        contentDescription = context.getString(R.string.cd_widget_vehicle_illustration),
        modifier = GlanceModifier.size(68.dp).clickable(actionStartActivity(dashboardIntent)),
      )
    }

    Box(
      modifier = GlanceModifier.fillMaxSize().padding(start = 44.dp, end = 8.dp),
      contentAlignment = Alignment.BottomEnd,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        FloatingActionPill(
          label = "+BBM",
          iconRes = R.drawable.ic_widget_fuel,
          backgroundRes = R.drawable.widget_pill_fuel,
          contentColorRes = R.color.widget_pill_fuel_fg,
          onClick = actionStartActivity(addFuelIntent),
          compact = true,
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        FloatingActionPill(
          label = "+Srv",
          iconRes = R.drawable.ic_widget_service,
          backgroundRes = R.drawable.widget_pill_service,
          contentColorRes = R.color.widget_pill_service_fg,
          onClick = actionStartActivity(addServiceIntent),
          compact = true,
        )
      }
    }
  }
}

@Composable
private fun CompactBarLayout(state: MotoLogWidgetState) {
  val context = LocalContext.current
  val dashboardIntent =
    MotoLogWidgetIntents.createLaunchIntent(
      context = context,
      widgetAction = MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD,
      vehicleId = state.vehicleId,
    )
  val vehicleIllustration =
    if (state.vehicleType.equals("MOBIL", ignoreCase = true)) {
      R.drawable.ic_vehicle_car
    } else {
      R.drawable.ic_vehicle_motorcycle
    }

  Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
    Box(modifier = GlanceModifier.fillMaxSize().padding(start = 24.dp, top = 4.dp, end = 4.dp, bottom = 4.dp)) {
      Row(
        modifier =
          GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .clickable(actionStartActivity(dashboardIntent))
            .padding(start = 28.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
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
            text = state.kpiValueText,
            style =
              TextStyle(
                color = ColorProvider(statusColorFor(state.urgency)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
        if (state.vehiclesCount > 1) {
          Box(
            modifier =
              GlanceModifier.size(34.dp)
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
      }
    }

    Image(
      provider = ImageProvider(vehicleIllustration),
      contentDescription = context.getString(R.string.cd_widget_vehicle_illustration),
      modifier = GlanceModifier.size(52.dp).clickable(actionStartActivity(dashboardIntent)),
    )
  }
}

@Composable
private fun FloatingActionPill(
  label: String,
  iconRes: Int,
  backgroundRes: Int,
  contentColorRes: Int,
  onClick: androidx.glance.action.Action,
  compact: Boolean = false,
) {
  Row(
    modifier =
      GlanceModifier.height(48.dp)
        .background(ImageProvider(backgroundRes))
        .clickable(onClick)
        .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Image(
      provider = ImageProvider(iconRes),
      contentDescription = label,
      colorFilter = ColorFilter.tint(ColorProvider(contentColorRes)),
      modifier = GlanceModifier.size(if (compact) 14.dp else 16.dp),
    )
    Spacer(modifier = GlanceModifier.width(5.dp))
    Text(
      text = label,
      style =
        TextStyle(
          color = ColorProvider(contentColorRes),
          fontSize = if (compact) 11.sp else 12.sp,
          fontWeight = FontWeight.Bold,
        ),
      maxLines = 1,
    )
  }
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
