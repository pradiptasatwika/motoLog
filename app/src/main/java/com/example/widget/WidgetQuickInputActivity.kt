package com.example.widget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.MotoLogDatabase
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.MotoLogRepository
import com.example.ui.theme.LocalIsVintageChrome
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.MotoFormTextField
import com.example.ui.theme.MotoLogTheme
import com.example.ui.theme.VintageColors
import com.example.ui.theme.VintageWalnutColorScheme
import com.example.ui.theme.VintageWalnutPalette
import com.example.ui.theme.retroFilterChipBorder
import com.example.ui.theme.retroFilterChipColors
import com.example.ui.theme.retroOutlinedButtonBorder
import com.example.ui.theme.retroOutlinedButtonColors
import com.example.ui.theme.retroSwitchColors
import com.example.ui.theme.vintageChromeBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.round

private data class QuickInputRequest(
  val isFuel: Boolean,
  val vehicleId: Long,
  val nonce: Long = System.nanoTime(),
)

private data class QuickInputSnapshot(
  val prefs: UserPreferences = UserPreferences(),
  val vehicles: List<VehicleEntity> = emptyList(),
  val servicePresets: List<ServicePresetEntity> = emptyList(),
  val fuelPresets: List<FuelPresetEntity> = emptyList(),
)

/**
 * Isolated translucent floating overlay launched directly from either MotoLog widget's
 * + BBM / + Servis buttons so users can record entries right over their Home Screen
 * without bringing the main app window to the foreground.
 */
class WidgetQuickInputActivity : ComponentActivity() {

  private val requestFlow = MutableStateFlow(QuickInputRequest(isFuel = true, vehicleId = -1L))

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    updateRequestFromIntent(intent)

    setContent {
      val appContext = applicationContext
      val dao = remember { MotoLogDatabase.getInstance(appContext).motoLogDao() }
      val prefsRepo = remember { UserPreferencesRepository(appContext) }
      val repository = remember { MotoLogRepository(appContext, dao, prefsRepo) }

      var snapshot by remember { mutableStateOf<QuickInputSnapshot?>(null) }
      var currentRequest by remember { mutableStateOf(requestFlow.value) }
      var isSaving by remember { mutableStateOf(false) }
      val scope = rememberCoroutineScope()

      LaunchedEffect(Unit) {
        requestFlow.collect { req -> currentRequest = req }
      }

      LaunchedEffect(Unit) {
        val loaded =
          withContext(Dispatchers.IO) {
            repository.ensureDefaultPresetsSeeded()
            QuickInputSnapshot(
              prefs = prefsRepo.preferencesFlow.first(),
              vehicles = dao.getAllVehiclesOnce().sortedWith(compareBy({ it.createdAt }, { it.id })),
              servicePresets = dao.getAllServicePresetsOnce(),
              fuelPresets = dao.getAllFuelPresetsOnce(),
            )
          }
        snapshot = loaded
      }

      BackHandler { finishQuietly() }

      val activePrefs = snapshot?.prefs ?: UserPreferences()
      MotoLogTheme(prefs = activePrefs) {
        val isVintage = LocalIsVintageChrome.current
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Transparent)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isSaving) finishQuietly() },
              )
              .statusBarsPadding()
              .navigationBarsPadding()
              .imePadding()
              .padding(horizontal = 16.dp, vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          TranslucentQuickPanelSurface(
            isVintage = isVintage,
            modifier =
              Modifier.widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = {},
                ),
          ) {
            val data = snapshot
            when {
              data == null -> {
                Box(
                  modifier = Modifier.fillMaxWidth().padding(32.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator(
                    color = LocalMotoPalette.current.primary,
                    modifier = Modifier.size(30.dp),
                  )
                }
              }
              data.vehicles.isEmpty() -> {
                NoVehicleQuickPrompt(
                  onOpenApp = {
                    startActivity(
                      Intent(this@WidgetQuickInputActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                      }
                    )
                    finishQuietly()
                  },
                  onDismiss = { finishQuietly() },
                )
              }
              currentRequest.isFuel -> {
                QuickFuelPanelContent(
                  keyNonce = currentRequest.nonce,
                  vehicles = data.vehicles,
                  presets = data.fuelPresets,
                  initialVehicleId = currentRequest.vehicleId.takeIf { id ->
                    data.vehicles.any { it.id == id }
                  } ?: data.prefs.selectedVehicleId.takeIf { id ->
                    data.vehicles.any { it.id == id }
                  } ?: data.vehicles.first().id,
                  isSaving = isSaving,
                  onDismiss = { finishQuietly() },
                  onSave = { record ->
                    if (!isSaving) {
                      isSaving = true
                      scope.launch {
                        withContext(Dispatchers.IO) {
                          repository.saveFuelRecord(record)
                          WidgetSyncManager.refreshAll(appContext)
                        }
                        Toast.makeText(
                          this@WidgetQuickInputActivity,
                          "BBM berhasil dicatat",
                          Toast.LENGTH_SHORT,
                        ).show()
                        finishQuietly()
                      }
                    }
                  },
                )
              }
              else -> {
                QuickServicePanelContent(
                  keyNonce = currentRequest.nonce,
                  vehicles = data.vehicles,
                  presets = data.servicePresets,
                  initialVehicleId = currentRequest.vehicleId.takeIf { id ->
                    data.vehicles.any { it.id == id }
                  } ?: data.prefs.selectedVehicleId.takeIf { id ->
                    data.vehicles.any { it.id == id }
                  } ?: data.vehicles.first().id,
                  isSaving = isSaving,
                  onDismiss = { finishQuietly() },
                  onSave = { record ->
                    if (!isSaving) {
                      isSaving = true
                      scope.launch {
                        withContext(Dispatchers.IO) {
                          repository.saveServiceRecord(record)
                          WidgetSyncManager.refreshAll(appContext)
                        }
                        Toast.makeText(
                          this@WidgetQuickInputActivity,
                          "Servis berhasil dicatat",
                          Toast.LENGTH_SHORT,
                        ).show()
                        finishQuietly()
                      }
                    }
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    updateRequestFromIntent(intent)
  }

  private fun updateRequestFromIntent(intent: Intent?) {
    val actionStr =
      intent?.getStringExtra(MotoLogWidgetIntents.EXTRA_WIDGET_ACTION) ?: intent?.action
    val vehicleId = intent?.getLongExtra(MotoLogWidgetIntents.EXTRA_VEHICLE_ID, -1L) ?: -1L
    requestFlow.value =
      QuickInputRequest(
        isFuel = actionStr != MotoLogWidgetIntents.ACTION_ADD_SERVICE,
        vehicleId = vehicleId,
      )
  }

  private fun finishQuietly() {
    finish()
    @Suppress("DEPRECATION")
    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
  }
}

/**
 * Semi-transparent 80% floating panel container matching the active MotoLog theme
 * (including walnut wood + chrome bezel when Klasik Retro is active).
 */
@Composable
private fun TranslucentQuickPanelSurface(
  isVintage: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(26.dp)
  if (isVintage) {
    val walnut80 =
      Brush.verticalGradient(
        colors =
          listOf(
            VintageColors.WalnutLight.copy(alpha = 0.80f),
            VintageColors.WalnutMid.copy(alpha = 0.80f),
            VintageColors.WalnutDark.copy(alpha = 0.80f),
          )
      )
    Box(
      modifier =
        modifier
          .clip(shape)
          .background(walnut80)
          .border(1.5.dp, vintageChromeBrush(), shape)
          .drawBehind {
            val grooves = listOf(0.08f, 0.22f, 0.78f, 0.92f)
            grooves.forEach { ratio ->
              val x = size.width * ratio
              drawLine(
                color = VintageColors.WalnutSeam.copy(alpha = 0.18f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 2.dp.toPx(),
              )
            }
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                  startY = 0f,
                  endY = 22.dp.toPx(),
                ),
              size = Size(size.width, 22.dp.toPx()),
            )
          }
    ) {
      CompositionLocalProvider(LocalMotoPalette provides VintageWalnutPalette) {
        MaterialTheme(
          colorScheme = VintageWalnutColorScheme,
          typography = MaterialTheme.typography,
          shapes = MaterialTheme.shapes,
          content = content,
        )
      }
    }
  } else {
    val palette = LocalMotoPalette.current
    Box(
      modifier =
        modifier
          .clip(shape)
          .background(palette.surface.copy(alpha = 0.80f))
          .border(1.2.dp, palette.primary.copy(alpha = 0.45f), shape)
    ) {
      content()
    }
  }
}

@Composable
private fun QuickPanelHeader(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  onDismiss: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val isVintage = LocalIsVintageChrome.current
  Row(
    modifier =
      Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = if (isVintage) 0.24f else 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = palette.textPrimary,
        fontWeight = FontWeight.Bold,
      )
    }
    IconButton(
      onClick = onDismiss,
      modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_panel_close_btn"),
    ) {
      Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = palette.textMuted)
    }
  }
  HorizontalDivider(
    color = if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.45f) else palette.border,
  )
}

@Composable
private fun NoVehicleQuickPrompt(
  onOpenApp: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
    Text(
      text = "Belum Ada Kendaraan",
      style = MaterialTheme.typography.titleMedium,
      color = palette.textPrimary,
      fontWeight = FontWeight.Bold,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Tambahkan kendaraan pertama di MotoLog terlebih dahulu sebelum mencatat cepat dari widget.",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
    )
    Spacer(modifier = Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(
        onClick = onDismiss,
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Tutup")
      }
      Button(
        onClick = onOpenApp,
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Text("Buka MotoLog", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun QuickFuelPanelContent(
  keyNonce: Long,
  vehicles: List<VehicleEntity>,
  presets: List<FuelPresetEntity>,
  initialVehicleId: Long,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (FuelRecordEntity) -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = LocalMotoPalette.current
  var selectedVehicleId by remember(keyNonce, initialVehicleId) { mutableLongStateOf(initialVehicleId) }
  val activeVehicle = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.first()
  val relevantPresets =
    remember(presets, activeVehicle.type) {
      AnalyticsCalculator.fuelPresetsForVehicleType(presets, activeVehicle.type)
    }

  var selectedPresetId by remember(keyNonce) { mutableStateOf(relevantPresets.firstOrNull()?.id) }
  var fuelName by remember(keyNonce) { mutableStateOf(relevantPresets.firstOrNull()?.name ?: "Pertalite") }
  var priceText by remember(keyNonce) {
    mutableStateOf((relevantPresets.firstOrNull()?.defaultPricePerLiter ?: 10_000.0).toLong().toString())
  }
  var totalCostText by remember(keyNonce) { mutableStateOf("") }
  var litersText by remember(keyNonce) { mutableStateOf("") }
  var odometerText by remember(keyNonce, initialVehicleId) {
    mutableStateOf(activeVehicle.currentOdometerKm.toString())
  }
  var isFullTank by remember(keyNonce) { mutableStateOf(true) }
  var errorMsg by remember(keyNonce) { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxWidth()) {
    QuickPanelHeader(
      title = "Catat Cepat BBM",
      icon = Icons.Rounded.LocalGasStation,
      accent = palette.fuelAccent,
      onDismiss = onDismiss,
    )

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (vehicles.size > 1) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          vehicles.forEach { v ->
            val selected = v.id == selectedVehicleId
            FilterChip(
              selected = selected,
              onClick = {
                selectedVehicleId = v.id
                odometerText = v.currentOdometerKm.toString()
              },
              label = { Text(v.name, maxLines = 1) },
              colors = retroFilterChipColors(accentColor = palette.primary),
              border = retroFilterChipBorder(selected = selected, accentColor = palette.primary),
            )
          }
        }
      }

      // Preset Fuel Chips
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        relevantPresets.forEach { preset ->
          val selected = fuelName.equals(preset.name, ignoreCase = true)
          FilterChip(
            selected = selected,
            onClick = {
              selectedPresetId = preset.id
              fuelName = preset.name
              val p = preset.defaultPricePerLiter
              priceText = p.toLong().toString()
              val totalVal = totalCostText.toDoubleOrNull()
              val litVal = litersText.replace(",", ".").toDoubleOrNull()
              if (totalVal != null && totalVal > 0 && p > 0) {
                litersText = String.format(Locale.US, "%.2f", totalVal / p)
              } else if (litVal != null && litVal > 0 && p > 0) {
                totalCostText = round(litVal * p).toLong().toString()
              }
            },
            label = { Text(preset.name, maxLines = 1) },
            colors = retroFilterChipColors(accentColor = palette.fuelAccent),
            border = retroFilterChipBorder(selected = selected, accentColor = palette.fuelAccent),
          )
        }
      }

      // Quick Nominals
      val nominals = remember { listOf(20_000L, 35_000L, 50_000L, 100_000L, 150_000L) }
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        nominals.forEach { nominal ->
          val chosen = totalCostText == nominal.toString()
          val bg =
            when {
              isVintage && chosen -> VintageColors.AmberAccent
              isVintage -> VintageColors.WalnutDark.copy(alpha = 0.78f)
              chosen -> palette.primary.copy(alpha = 0.25f)
              else -> palette.surfaceVariant.copy(alpha = 0.85f)
            }
          val fg =
            when {
              isVintage && chosen -> VintageColors.OnAmber
              isVintage -> VintageColors.IvoryText
              chosen -> palette.primary
              else -> palette.textMuted
            }
          Surface(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                  totalCostText = nominal.toString()
                  val p = priceText.toDoubleOrNull()
                  if (p != null && p > 0) {
                    litersText = String.format(Locale.US, "%.2f", nominal / p)
                  }
                  errorMsg = null
                },
            shape = RoundedCornerShape(999.dp),
            color = bg,
            border =
              BorderStroke(
                1.dp,
                if (chosen) {
                  if (isVintage) VintageColors.AmberAccent else palette.primary
                } else {
                  if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.5f) else palette.border
                },
              ),
          ) {
            Text(
              text = "${nominal / 1000}rb",
              style = MaterialTheme.typography.labelSmall,
              color = fg,
              fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Row: Total Cost <-> Liters
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MotoFormTextField(
          value = totalCostText,
          onValueChange = { raw ->
            val clean = raw.filter(Char::isDigit)
            totalCostText = clean
            val cost = clean.toDoubleOrNull()
            val p = priceText.toDoubleOrNull()
            if (cost != null && p != null && p > 0) {
              litersText = String.format(Locale.US, "%.2f", cost / p)
            } else if (clean.isEmpty()) {
              litersText = ""
            }
            errorMsg = null
          },
          label = "Total Bayar (Rp)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1.1f).testTag("quick_fuel_cost_input"),
        )
        MotoFormTextField(
          value = litersText,
          onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
            litersText = filtered
            val lit = filtered.replace(",", ".").toDoubleOrNull()
            val p = priceText.toDoubleOrNull()
            if (lit != null && p != null && p > 0) {
              totalCostText = round(lit * p).toLong().toString()
            } else if (filtered.isEmpty()) {
              totalCostText = ""
            }
            errorMsg = null
          },
          label = "Volume (L)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(0.9f).testTag("quick_fuel_liters_input"),
        )
      }

      // Row: Odometer | Harga / L
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MotoFormTextField(
          value = odometerText,
          onValueChange = { odometerText = it.filter(Char::isDigit) },
          label = "Odometer (km)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1.05f).testTag("quick_fuel_odo_input"),
        )
        MotoFormTextField(
          value = priceText,
          onValueChange = { raw ->
            val clean = raw.filter(Char::isDigit)
            priceText = clean
            val p = clean.toDoubleOrNull()
            val cost = totalCostText.toDoubleOrNull()
            val lit = litersText.replace(",", ".").toDoubleOrNull()
            if (p != null && p > 0) {
              if (cost != null && cost > 0) {
                litersText = String.format(Locale.US, "%.2f", cost / p)
              } else if (lit != null && lit > 0) {
                totalCostText = round(lit * p).toLong().toString()
              }
            }
          },
          label = "Harga / L",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(0.95f),
        )
      }

      // Compact Full Tank Row
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { isFullTank = !isFullTank },
        shape = RoundedCornerShape(12.dp),
        color = if (isVintage) VintageColors.CreamDial.copy(alpha = 0.94f) else palette.surfaceVariant.copy(alpha = 0.85f),
        border =
          if (isVintage) BorderStroke(1.2.dp, VintageColors.ChromeMid.copy(alpha = 0.85f))
          else BorderStroke(1.dp, palette.border),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Isi Penuh (Full Tank)",
            style = MaterialTheme.typography.labelLarge,
            color = if (isVintage) VintageColors.DialInk else palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Switch(
            checked = isFullTank,
            onCheckedChange = { isFullTank = it },
            colors = retroSwitchColors(),
          )
        }
      }

      if (errorMsg != null) {
        Text(errorMsg!!, color = palette.dangerColor, style = MaterialTheme.typography.bodySmall)
      }
    }

    HorizontalDivider(
      color = if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.45f) else palette.border,
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = onDismiss,
        enabled = !isSaving,
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Button(
        onClick = {
          val price = priceText.toDoubleOrNull() ?: 0.0
          val total = totalCostText.replace(",", ".").toDoubleOrNull() ?: 0.0
          val lit =
            litersText.replace(",", ".").toDoubleOrNull()
              ?: if (price > 0 && total > 0) total / price else 0.0
          if (fuelName.isBlank()) {
            errorMsg = "Pilih jenis BBM terlebih dahulu."
            return@Button
          }
          if (total <= 0.0 && lit <= 0.0) {
            errorMsg = "Isi total bayar atau jumlah liter."
            return@Button
          }
          val finalTotal = if (total > 0) total else lit * price
          val finalLiters = if (lit > 0) lit else if (price > 0) finalTotal / price else 0.0
          onSave(
            FuelRecordEntity(
              vehicleId = selectedVehicleId,
              presetId = selectedPresetId,
              fuelName = fuelName.trim(),
              dateMillis = System.currentTimeMillis(),
              odometerKm = odometerText.toIntOrNull() ?: activeVehicle.currentOdometerKm,
              liters = finalLiters,
              totalCost = finalTotal,
              pricePerLiter =
                if (price > 0) price else if (finalLiters > 0) finalTotal / finalLiters else 0.0,
              isFullTank = isFullTank,
            )
          )
        },
        enabled = !isSaving,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.fuelAccent,
            contentColor = palette.onSecondary,
          ),
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("quick_save_fuel_btn"),
      ) {
        Text(if (isSaving) "Menyimpan…" else "Simpan BBM", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun QuickServicePanelContent(
  keyNonce: Long,
  vehicles: List<VehicleEntity>,
  presets: List<ServicePresetEntity>,
  initialVehicleId: Long,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (ServiceRecordEntity) -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = LocalMotoPalette.current
  var selectedVehicleId by remember(keyNonce, initialVehicleId) { mutableLongStateOf(initialVehicleId) }
  val activeVehicle = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.first()
  val relevantPresets =
    remember(presets, activeVehicle.type) {
      AnalyticsCalculator.presetsForVehicleType(presets, activeVehicle.type)
    }

  var selectedPresetId by remember(keyNonce) { mutableStateOf(relevantPresets.firstOrNull()?.id) }
  var categoryName by remember(keyNonce) {
    mutableStateOf(relevantPresets.firstOrNull()?.name ?: "Ganti Oli Mesin")
  }
  var odometerText by remember(keyNonce, initialVehicleId) {
    mutableStateOf(activeVehicle.currentOdometerKm.toString())
  }
  var costText by remember(keyNonce) { mutableStateOf("") }
  var intervalKmText by remember(keyNonce) {
    mutableStateOf((relevantPresets.firstOrNull()?.intervalKm ?: 3000).toString())
  }
  var intervalDaysText by remember(keyNonce) {
    mutableStateOf((relevantPresets.firstOrNull()?.intervalDays ?: 90).toString())
  }
  var errorMsg by remember(keyNonce) { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxWidth()) {
    QuickPanelHeader(
      title = "Catat Cepat Servis",
      icon = Icons.Rounded.Build,
      accent = palette.serviceAccent,
      onDismiss = onDismiss,
    )

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (vehicles.size > 1) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          vehicles.forEach { v ->
            val selected = v.id == selectedVehicleId
            FilterChip(
              selected = selected,
              onClick = {
                selectedVehicleId = v.id
                odometerText = v.currentOdometerKm.toString()
              },
              label = { Text(v.name, maxLines = 1) },
              colors = retroFilterChipColors(accentColor = palette.primary),
              border = retroFilterChipBorder(selected = selected, accentColor = palette.primary),
            )
          }
        }
      }

      // Preset Category Chips
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        relevantPresets.forEach { preset ->
          val selected = categoryName.equals(preset.name, ignoreCase = true)
          FilterChip(
            selected = selected,
            onClick = {
              selectedPresetId = preset.id
              categoryName = preset.name
              intervalKmText = preset.intervalKm.toString()
              intervalDaysText = preset.intervalDays.toString()
              errorMsg = null
            },
            label = { Text(preset.name, maxLines = 1) },
            colors = retroFilterChipColors(accentColor = palette.serviceAccent),
            border = retroFilterChipBorder(selected = selected, accentColor = palette.serviceAccent),
          )
        }
      }

      MotoFormTextField(
        value = categoryName,
        onValueChange = { typed ->
          categoryName = typed
          val exact = relevantPresets.firstOrNull { it.name.equals(typed.trim(), ignoreCase = true) }
          selectedPresetId = exact?.id
          if (exact != null) {
            intervalKmText = exact.intervalKm.toString()
            intervalDaysText = exact.intervalDays.toString()
          }
          errorMsg = null
        },
        label = "Kategori Servis *",
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quick_service_category_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MotoFormTextField(
          value = odometerText,
          onValueChange = { odometerText = it.filter(Char::isDigit) },
          label = "Odometer (km)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("quick_service_odo_input"),
        )
        MotoFormTextField(
          value = costText,
          onValueChange = { costText = it.filter(Char::isDigit) },
          label = "Biaya (Rp)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("quick_service_cost_input"),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MotoFormTextField(
          value = intervalKmText,
          onValueChange = { intervalKmText = it.filter(Char::isDigit) },
          label = "Interval (km)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        MotoFormTextField(
          value = intervalDaysText,
          onValueChange = { intervalDaysText = it.filter(Char::isDigit) },
          label = "Interval (hari)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      if (errorMsg != null) {
        Text(errorMsg!!, color = palette.dangerColor, style = MaterialTheme.typography.bodySmall)
      }
    }

    HorizontalDivider(
      color = if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.45f) else palette.border,
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = onDismiss,
        enabled = !isSaving,
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Button(
        onClick = {
          if (categoryName.isBlank()) {
            errorMsg = "Nama kategori servis wajib diisi."
            return@Button
          }
          onSave(
            ServiceRecordEntity(
              vehicleId = selectedVehicleId,
              presetId = selectedPresetId,
              categoryName = categoryName.trim(),
              dateMillis = System.currentTimeMillis(),
              odometerKm = odometerText.toIntOrNull() ?: activeVehicle.currentOdometerKm,
              cost = costText.toDoubleOrNull() ?: 0.0,
              nextIntervalKm = (intervalKmText.toIntOrNull() ?: 3000).coerceAtLeast(100),
              nextIntervalDays = (intervalDaysText.toIntOrNull() ?: 90).coerceAtLeast(7),
            )
          )
        },
        enabled = !isSaving,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.serviceAccent,
            contentColor = if (isVintage) VintageColors.IvoryText else palette.onPrimary,
          ),
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("quick_save_service_btn"),
      ) {
        Text(if (isSaving) "Menyimpan…" else "Simpan Servis", fontWeight = FontWeight.Bold)
      }
    }
  }
}
