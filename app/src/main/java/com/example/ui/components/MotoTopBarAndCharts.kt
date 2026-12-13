package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.VehicleEntity
import com.example.data.repository.MonthlyExpensePoint
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.util.Formatters
import kotlin.math.max

@Composable
fun MotoAppHeader(
  onStartTutorial: () -> Unit,
  modifier: Modifier = Modifier,
  onRegisterHelpBounds: ((Rect) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      // Mini MotoLog emblem badge
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.primary.copy(alpha = 0.16f))
            .border(1.dp, palette.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.TwoWheeler,
          contentDescription = "Logo MotoLog",
          tint = palette.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = "MotoLog",
        style = MaterialTheme.typography.titleLarge,
        color = palette.textPrimary,
        fontWeight = FontWeight.ExtraBold,
      )
      Spacer(modifier = Modifier.width(8.dp))
      // Version badge right next to app name
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.primary.copy(alpha = 0.15f),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
      ) {
        Text(
          text = "v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelSmall,
          color = palette.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }

    IconButton(
      onClick = onStartTutorial,
      modifier =
        Modifier.minimumInteractiveComponentSize()
          .then(
            if (onRegisterHelpBounds != null) {
              Modifier.onGloballyPositioned { onRegisterHelpBounds(it.boundsInRoot()) }
            } else Modifier
          )
          .testTag("tutorial_trigger_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
        contentDescription = "Tutorial Interaktif",
        tint = palette.textMuted,
      )
    }
  }
}

@Composable
fun VehicleSwitcherStrip(
  vehicles: List<VehicleEntity>,
  activeVehicleId: Long?,
  onSelectVehicle: (Long) -> Unit,
  onAddVehicle: () -> Unit,
  onRegisterBounds: ((Rect) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp)
        .then(
          if (onRegisterBounds != null) {
            Modifier.onGloballyPositioned { onRegisterBounds(it.boundsInRoot()) }
          } else Modifier
        )
        .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    vehicles.forEach { vehicle ->
      val isSelected = vehicle.id == activeVehicleId
      val vehicleColor = parseHexColorOrNull(vehicle.accentColorHex) ?: palette.primary
      val icon =
        if (vehicle.type == "MOBIL") Icons.Rounded.DirectionsCar else Icons.Rounded.TwoWheeler

      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) vehicleColor.copy(alpha = 0.18f) else palette.surface)
            .border(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) vehicleColor else palette.border,
              shape = RoundedCornerShape(14.dp),
            )
            .clickable { onSelectVehicle(vehicle.id) }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("vehicle_chip_${vehicle.id}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = vehicle.type,
          tint = if (isSelected) vehicleColor else palette.textMuted,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = vehicle.name,
          style = MaterialTheme.typography.labelLarge,
          color = if (isSelected) palette.textPrimary else palette.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = Formatters.km(vehicle.currentOdometerKm),
          style = MaterialTheme.typography.labelSmall,
          color = if (isSelected) vehicleColor else palette.textMuted,
        )
      }
    }

    Row(
      modifier =
        Modifier.clip(RoundedCornerShape(14.dp))
          .background(palette.surfaceVariant)
          .border(1.dp, palette.border, RoundedCornerShape(14.dp))
          .clickable(onClick = onAddVehicle)
          .minimumInteractiveComponentSize()
          .padding(horizontal = 12.dp, vertical = 6.dp)
          .testTag("add_vehicle_chip"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = "Tambah Kendaraan",
        tint = palette.primary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "Kendaraan",
        style = MaterialTheme.typography.labelLarge,
        color = palette.primary,
      )
    }
  }
}

@Composable
fun MonthlyExpenseChartCard(
  points: List<MonthlyExpensePoint>,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  borderless: Boolean = false,
  onRegisterBounds: ((Rect) -> Unit)? = null,
) {
  val palette = LocalMotoPalette.current
  var selectedIndex by remember(points) {
    mutableIntStateOf((points.indexOfLast { it.totalCost > 0 }).takeIf { it >= 0 } ?: points.lastIndex)
  }
  val maxTotal = remember(points) { max(1.0, points.maxOfOrNull { it.totalCost } ?: 1.0) }
  val hasAnyExpense = remember(points) { points.any { it.totalCost > 0.0 } }

  val content: @Composable () -> Unit = {
    Column(
      modifier =
        Modifier.padding(
          horizontal = if (borderless) 0.dp else if (compact) 12.dp else 16.dp,
          vertical = if (borderless) 4.dp else if (compact) 12.dp else 16.dp,
        )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (compact) "Pengeluaran 6 Bulan" else "Pengeluaran Bulanan",
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
          )
          if (!compact) {
            Text(
              text = "Servis vs BBM (6 bulan terakhir)",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textMuted,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LegendDot(color = palette.serviceAccent, label = "Servis")
          LegendDot(color = palette.fuelAccent, label = "BBM")
        }
      }

      Spacer(modifier = Modifier.height(if (compact) 8.dp else 14.dp))

      if (!hasAnyExpense) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(if (compact) 76.dp else 130.dp)
              .background(palette.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada data pengeluaran. Catat servis atau BBM untuk melihat grafik.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            modifier = Modifier.padding(12.dp),
          )
        }
      } else {
        val barColorService = palette.serviceAccent
        val barColorFuel = palette.fuelAccent
        val gridColor = palette.border
        val highlightBg = palette.primary.copy(alpha = 0.12f)

        Canvas(
          modifier =
            Modifier.fillMaxWidth()
              .height(if (compact) 74.dp else 148.dp)
              .pointerInput(points) {
                detectTapGestures { offset ->
                  if (points.isNotEmpty()) {
                    val slotWidth = size.width.toFloat() / points.size
                    val tapped = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                    selectedIndex = tapped
                  }
                }
              }
        ) {
          val chartBottom = size.height - 8f
          val chartTop = 12f
          val usableHeight = chartBottom - chartTop
          val slotWidth = size.width / points.size.coerceAtLeast(1)
          val barWidth = (slotWidth * 0.44f).coerceAtMost(48f)

          // Horizontal dashed gridlines
          val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
          listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
            val y = chartBottom - (usableHeight * ratio)
            drawLine(
              color = gridColor.copy(alpha = 0.65f),
              start = Offset(0f, y),
              end = Offset(size.width, y),
              strokeWidth = 1.5f,
              pathEffect = dashEffect,
            )
          }

          points.forEachIndexed { index, point ->
            val slotLeft = index * slotWidth
            val barLeft = slotLeft + (slotWidth - barWidth) / 2f

            if (index == selectedIndex) {
              drawRoundRect(
                color = highlightBg,
                topLeft = Offset(slotLeft + 4f, 0f),
                size = Size(slotWidth - 8f, size.height),
                cornerRadius = CornerRadius(14f, 14f),
              )
            }

            val totalHeight = ((point.totalCost / maxTotal) * usableHeight).toFloat()
            val fuelHeight =
              if (point.totalCost > 0) ((point.fuelCost / maxTotal) * usableHeight).toFloat()
              else 0f
            val serviceHeight = (totalHeight - fuelHeight).coerceAtLeast(0f)

            // Draw BBM segment (bottom)
            if (fuelHeight > 0f) {
              drawRoundRect(
                color = barColorFuel,
                topLeft = Offset(barLeft, chartBottom - fuelHeight),
                size = Size(barWidth, fuelHeight),
                cornerRadius = CornerRadius(8f, 8f),
              )
            }

            // Draw Service segment (stacked on top)
            if (serviceHeight > 0f) {
              val gap = if (fuelHeight > 0f) 3f else 0f
              val topY = (chartBottom - fuelHeight - serviceHeight - gap).coerceAtLeast(chartTop)
              drawRoundRect(
                color = barColorService,
                topLeft = Offset(barLeft, topY),
                size = Size(barWidth, serviceHeight),
                cornerRadius = CornerRadius(8f, 8f),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
          points.forEachIndexed { index, point ->
            val isSel = index == selectedIndex
            Box(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { selectedIndex = index }
                  .padding(vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = point.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSel) palette.primary else palette.textMuted,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }

        val focused = points.getOrNull(selectedIndex)
        if (focused != null) {
          Spacer(modifier = Modifier.height(if (compact) 4.dp else 10.dp))
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .then(
                  if (borderless) {
                    Modifier.padding(vertical = 2.dp)
                  } else {
                    Modifier.background(palette.surfaceVariant, RoundedCornerShape(10.dp))
                      .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 10.dp)
                  }
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (compact) "${focused.fullLabel} • S:${focused.serviceCount} B:${focused.fuelCount}"
                else "${focused.fullLabel} (${focused.serviceCount}x Servis, ${focused.fuelCount}x BBM)",
              style = MaterialTheme.typography.labelSmall,
              color = palette.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = Formatters.rupiah(focused.totalCost),
              style = MaterialTheme.typography.labelLarge,
              color = palette.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  val rootModifier =
    modifier
      .fillMaxWidth()
      .then(
        if (onRegisterBounds != null) {
          Modifier.onGloballyPositioned { onRegisterBounds(it.boundsInRoot()) }
        } else Modifier
      )
      .animateContentSize()

  if (borderless) {
    Box(modifier = rootModifier) { content() }
  } else {
    Surface(
      modifier = rootModifier,
      shape = RoundedCornerShape(20.dp),
      color = palette.surface,
      border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
    ) {
      content()
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  val palette = LocalMotoPalette.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
    Spacer(modifier = Modifier.width(5.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
  }
}
