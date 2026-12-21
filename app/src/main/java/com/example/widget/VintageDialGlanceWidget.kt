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

class VintageDialGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = VintageDialGlanceWidget()
}

class VintageDialGlanceWidget : GlanceAppWidget() {

  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val initialRaw = WidgetStateLoader.loadRaw(context)
    val rawFlow = WidgetStateLoader.observeRaw(context)

    provideContent {
      val glancePrefs = currentState<Preferences>()
      val widgetVehicleOverrideId =
        glancePrefs[MotoLogGlanceWidget.KEY_WIDGET_VEHICLE_ID] ?: -1L
      @Suppress("UNUSED_VARIABLE")
      val revision = glancePrefs[MotoLogGlanceWidget.KEY_WIDGET_REVISION] ?: 0
      val liveRaw by rawFlow.collectAsState(initial = initialRaw)
      val state = WidgetStateLoader.buildState(liveRaw, widgetVehicleOverrideId)

      GlanceTheme {
        VintageDialWidgetContent(state = state)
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
      RemoteViews(context.packageName, R.layout.widget_vintage_dial_preview)
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }
}

private val VintageIvory = Color(0xFFF7EBD5)
private val VintageIvoryMuted = Color(0xFFDCC39E)
private val VintageWalnutInk = Color(0xFF2B170C)
private val VintageTealInk = Color(0xFF0E2926)
private val VintageAmber = Color(0xFFF4A24E)
private val VintageRed = Color(0xFFC8432E)
private val VintageGreen = Color(0xFF56A868)

@Composable
private fun VintageDialWidgetContent(state: MotoLogWidgetState) {
  val size = LocalSize.current
  val context = LocalContext.current
  val isSmall = size.width < 165.dp || size.height < 165.dp
  val isWideLayout = size.width >= 265.dp && size.height >= 145.dp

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

  val dialBitmap =
    VintageDialRenderer.renderDialBitmap(
      state = state,
      sizePx = if (isSmall) 300 else 384,
      compact = isSmall,
    )

  // 100% transparent root so the circular chrome & walnut speedometer floats freely on wallpaper
  Box(
    modifier = GlanceModifier.fillMaxSize().background(Color.Transparent),
    contentAlignment = Alignment.Center,
  ) {
    if (isWideLayout) {
      WideVintageDialLayout(
        state = state,
        dialBitmap = dialBitmap,
        onOpenDashboard = actionStartActivity(dashboardIntent),
        onAddFuel = actionStartActivity(addFuelIntent),
        onAddService = actionStartActivity(addServiceIntent),
      )
    } else {
      RoundVintageDialLayout(
        state = state,
        dialBitmap = dialBitmap,
        isSmall = isSmall,
        onOpenDashboard = actionStartActivity(dashboardIntent),
        onAddFuel = actionStartActivity(addFuelIntent),
        onAddService = actionStartActivity(addServiceIntent),
      )
    }
  }
}

@Composable
private fun RoundVintageDialLayout(
  state: MotoLogWidgetState,
  dialBitmap: android.graphics.Bitmap,
  isSmall: Boolean,
  onOpenDashboard: androidx.glance.action.Action,
  onAddFuel: androidx.glance.action.Action,
  onAddService: androidx.glance.action.Action,
) {
  val context = LocalContext.current
  val bottomReserve = if (isSmall) 22.dp else 30.dp
  val pillHeight = if (isSmall) 40.dp else 48.dp
  val pillHorizontalPad = if (isSmall) 14.dp else 18.dp
  val iconSize = if (isSmall) 17.dp else 19.dp
  val fontSp = if (isSmall) 11.sp else 13.sp

  Box(
    modifier = GlanceModifier.fillMaxSize().background(Color.Transparent),
    contentAlignment = Alignment.Center,
  ) {
    // Layer 1: Circular Speedometer Dial Bitmap (clickable -> Dashboard)
    Box(
      modifier =
        GlanceModifier.fillMaxSize()
          .padding(bottom = bottomReserve)
          .clickable(onOpenDashboard),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        provider = ImageProvider(dialBitmap),
        contentDescription = context.getString(R.string.widget_vintage_dial_name),
        contentScale = ContentScale.Fit,
        modifier = GlanceModifier.fillMaxSize(),
      )
    }

    // Layer 2: Top-Right Sibling Chrome Swap Knob (strictly non-nested!)
    if (state.vehiclesCount > 1) {
      Box(
        modifier = GlanceModifier.fillMaxSize().padding(top = 4.dp, end = 4.dp),
        contentAlignment = Alignment.TopEnd,
      ) {
        Box(
          modifier =
            GlanceModifier.size(if (isSmall) 34.dp else 40.dp)
              .background(ImageProvider(R.drawable.widget_vintage_switch_knob))
              .clickable(actionRunCallback<SwitchVintageDialVehicleActionCallback>()),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_swap),
            contentDescription = context.getString(R.string.cd_widget_switch_vehicle),
            colorFilter = ColorFilter.tint(ColorProvider(VintageWalnutInk)),
            modifier = GlanceModifier.size(if (isSmall) 16.dp else 18.dp),
          )
        }
      }
    }

    // Layer 3: Enlarged Floating Bottom Action Satellites (Teal BBM & Red Srv)
    Box(
      modifier = GlanceModifier.fillMaxSize().padding(bottom = 0.dp),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Row(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // + BBM Pill
        Row(
          modifier =
            GlanceModifier.height(pillHeight)
              .background(ImageProvider(R.drawable.widget_vintage_pill_fuel))
              .clickable(onAddFuel)
              .padding(horizontal = pillHorizontalPad),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_fuel),
            contentDescription = context.getString(R.string.cd_add_fuel),
            colorFilter = ColorFilter.tint(ColorProvider(VintageTealInk)),
            modifier = GlanceModifier.size(iconSize),
          )
          if (!isSmall) {
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
              text = "BBM",
              style =
                TextStyle(
                  color = ColorProvider(VintageTealInk),
                  fontSize = fontSp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
          }
        }

        Spacer(modifier = GlanceModifier.width(if (isSmall) 14.dp else 18.dp))

        // + Srv Pill
        Row(
          modifier =
            GlanceModifier.height(pillHeight)
              .background(ImageProvider(R.drawable.widget_vintage_pill_service))
              .clickable(onAddService)
              .padding(horizontal = pillHorizontalPad),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_service),
            contentDescription = context.getString(R.string.cd_add_service),
            colorFilter = ColorFilter.tint(ColorProvider(VintageIvory)),
            modifier = GlanceModifier.size(iconSize),
          )
          if (!isSmall) {
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
              text = "Srv",
              style =
                TextStyle(
                  color = ColorProvider(VintageIvory),
                  fontSize = fontSp,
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

@Composable
private fun WideVintageDialLayout(
  state: MotoLogWidgetState,
  dialBitmap: android.graphics.Bitmap,
  onOpenDashboard: androidx.glance.action.Action,
  onAddFuel: androidx.glance.action.Action,
  onAddService: androidx.glance.action.Action,
) {
  val context = LocalContext.current
  val statusColor =
    when (state.urgency) {
      ServiceUrgency.OVERDUE -> Color(0xFFFF8A75)
      ServiceUrgency.SOON -> VintageAmber
      ServiceUrgency.SAFE -> VintageGreen
    }

  Row(
    modifier = GlanceModifier.fillMaxSize().background(Color.Transparent).padding(2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Left Hero: Round Classic Retro Speedometer Dial
    Box(
      modifier = GlanceModifier.size(146.dp).clickable(onOpenDashboard),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        provider = ImageProvider(dialBitmap),
        contentDescription = context.getString(R.string.widget_vintage_dial_name),
        contentScale = ContentScale.Fit,
        modifier = GlanceModifier.fillMaxSize(),
      )
    }

    Spacer(modifier = GlanceModifier.width(6.dp))

    // Right Floating Walnut Plaque & Satellite Pills
    Column(
      modifier = GlanceModifier.defaultWeight(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          GlanceModifier.fillMaxWidth()
            .background(ImageProvider(R.drawable.widget_vintage_walnut_plaque))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = GlanceModifier.defaultWeight().clickable(onOpenDashboard)) {
          Text(
            text = state.vehicleName,
            style =
              TextStyle(
                color = ColorProvider(VintageIvory),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 2,
          )
          Text(
            text = "${state.kpiTitle}: ${state.kpiValueText}",
            style =
              TextStyle(
                color = ColorProvider(statusColor),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
          Text(
            text = "BBM ${state.avgFuelText} • ${state.odometerText}",
            style =
              TextStyle(
                color = ColorProvider(VintageIvoryMuted),
                fontSize = 10.sp,
              ),
            maxLines = 1,
          )
        }

        if (state.vehiclesCount > 1) {
          Spacer(modifier = GlanceModifier.width(6.dp))
          Box(
            modifier =
              GlanceModifier.size(36.dp)
                .background(ImageProvider(R.drawable.widget_vintage_switch_knob))
                .clickable(actionRunCallback<SwitchVintageDialVehicleActionCallback>()),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              provider = ImageProvider(R.drawable.ic_widget_swap),
              contentDescription = context.getString(R.string.cd_widget_switch_vehicle),
              colorFilter = ColorFilter.tint(ColorProvider(VintageWalnutInk)),
              modifier = GlanceModifier.size(16.dp),
            )
          }
        }
      }

      Spacer(modifier = GlanceModifier.height(8.dp))

      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier =
            GlanceModifier.defaultWeight()
              .height(46.dp)
              .background(ImageProvider(R.drawable.widget_vintage_pill_fuel))
              .clickable(onAddFuel)
              .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_fuel),
            contentDescription = context.getString(R.string.cd_add_fuel),
            colorFilter = ColorFilter.tint(ColorProvider(VintageTealInk)),
            modifier = GlanceModifier.size(18.dp),
          )
          Spacer(modifier = GlanceModifier.width(5.dp))
          Text(
            text = "+ BBM",
            style =
              TextStyle(
                color = ColorProvider(VintageTealInk),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Row(
          modifier =
            GlanceModifier.defaultWeight()
              .height(46.dp)
              .background(ImageProvider(R.drawable.widget_vintage_pill_service))
              .clickable(onAddService)
              .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_service),
            contentDescription = context.getString(R.string.cd_add_service),
            colorFilter = ColorFilter.tint(ColorProvider(VintageIvory)),
            modifier = GlanceModifier.size(18.dp),
          )
          Spacer(modifier = GlanceModifier.width(5.dp))
          Text(
            text = "+ Servis",
            style =
              TextStyle(
                color = ColorProvider(VintageIvory),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
      }
    }
  }
}
