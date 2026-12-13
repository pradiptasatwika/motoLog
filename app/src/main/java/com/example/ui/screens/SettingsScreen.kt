package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.FuelPresetEntity
import com.example.data.local.ServicePresetEntity
import com.example.data.local.VehicleEntity
import com.example.data.preferences.AppFontOption
import com.example.data.preferences.BackupFrequency
import com.example.data.preferences.DashboardTemplate
import com.example.data.preferences.ThemePreset
import com.example.ui.MotoLogUiState
import com.example.ui.theme.AccentColorSwatches
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.MotoPalette
import com.example.ui.theme.TextColorSwatches
import com.example.ui.theme.fontFamilyFor
import com.example.ui.util.Formatters

enum class SettingsSubCategory(
  val shortLabel: String,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val testTag: String,
) {
  GARAGE(
    shortLabel = "Garasi",
    title = "Garasi & Preset",
    subtitle = "Kelola daftar kendaraan, kategori servis, dan jenis BBM",
    icon = Icons.Rounded.DirectionsCar,
    testTag = "fan_item_garage",
  ),
  APPEARANCE(
    shortLabel = "Tampilan",
    title = "Tampilan & Tema",
    subtitle = "Template tema, tata letak dashboard, font, dan warna",
    icon = Icons.Rounded.Palette,
    testTag = "fan_item_appearance",
  ),
  BACKUP(
    shortLabel = "Backup",
    title = "Backup & Data",
    subtitle = "Backup otomatis folder lokal, restore, & kelola catatan",
    icon = Icons.Rounded.Backup,
    testTag = "fan_item_backup",
  ),
  UPDATE(
    shortLabel = "Update",
    title = "Pembaruan GitHub",
    subtitle = "Cek rilis terbaru, unduh progresif, dan pasang APK",
    icon = Icons.Rounded.SystemUpdate,
    testTag = "fan_item_update",
  ),
  ABOUT(
    shortLabel = "Bantuan",
    title = "Bantuan & Tentang",
    subtitle = "Panduan interaktif & informasi versi aplikasi",
    icon = Icons.AutoMirrored.Rounded.HelpOutline,
    testTag = "fan_item_about",
  );

  fun accentColor(palette: MotoPalette): Color =
    when (this) {
      GARAGE -> palette.serviceAccent
      APPEARANCE -> palette.primary
      BACKUP -> palette.fuelAccent
      UPDATE -> palette.secondary
      ABOUT -> palette.safeColor
    }
}

data class SettingsCallbacks(
  val onAddVehicle: () -> Unit,
  val onEditVehicle: (VehicleEntity) -> Unit,
  val onSaveServicePreset: (ServicePresetEntity) -> Unit,
  val onDeleteServicePreset: (ServicePresetEntity) -> Unit,
  val onSaveFuelPreset: (FuelPresetEntity) -> Unit,
  val onDeleteFuelPreset: (FuelPresetEntity) -> Unit,
  val onSelectTheme: (ThemePreset) -> Unit,
  val onSelectDashboardTemplate: (DashboardTemplate) -> Unit,
  val onSelectFont: (AppFontOption) -> Unit,
  val onChangeFontScale: (Float) -> Unit,
  val onSelectTextColorHex: (String) -> Unit,
  val onSelectAccentColorHex: (String) -> Unit,
  val onResetVisual: () -> Unit,
  val onPickBackupFolder: () -> Unit,
  val onToggleAutoBackupOnInput: (Boolean) -> Unit,
  val onSelectBackupFrequency: (BackupFrequency) -> Unit,
  val onManualBackupNow: () -> Unit,
  val onPickRestoreFile: () -> Unit,
  val onLoadSampleData: () -> Unit,
  val onResetAllData: () -> Unit,
  val onSaveGithubRepo: (String) -> Unit,
  val onToggleAutoCheckUpdate: (Boolean) -> Unit,
  val onCheckUpdatesNow: () -> Unit,
  val onRestartTutorial: () -> Unit,
)

@Composable
fun SettingsSubCategoryContent(
  category: SettingsSubCategory,
  uiState: MotoLogUiState,
  callbacks: SettingsCallbacks,
  onOpenServicePresets: () -> Unit,
  onOpenFuelPresets: () -> Unit,
  onOpenRepoDialog: () -> Unit,
  onOpenChangelogDialog: () -> Unit,
  onRequestResetConfirm: () -> Unit,
) {
  when (category) {
    SettingsSubCategory.GARAGE ->
      GarageSettingsPanel(
        uiState = uiState,
        onAddVehicle = callbacks.onAddVehicle,
        onEditVehicle = callbacks.onEditVehicle,
        onOpenServicePresets = onOpenServicePresets,
        onOpenFuelPresets = onOpenFuelPresets,
      )

    SettingsSubCategory.APPEARANCE ->
      AppearanceSettingsPanel(
        uiState = uiState,
        onSelectTheme = callbacks.onSelectTheme,
        onSelectDashboardTemplate = callbacks.onSelectDashboardTemplate,
        onSelectFont = callbacks.onSelectFont,
        onChangeFontScale = callbacks.onChangeFontScale,
        onSelectAccentColorHex = callbacks.onSelectAccentColorHex,
        onSelectTextColorHex = callbacks.onSelectTextColorHex,
        onResetVisual = callbacks.onResetVisual,
      )

    SettingsSubCategory.BACKUP ->
      BackupSettingsPanel(
        uiState = uiState,
        onPickBackupFolder = callbacks.onPickBackupFolder,
        onToggleAutoBackupOnInput = callbacks.onToggleAutoBackupOnInput,
        onSelectBackupFrequency = callbacks.onSelectBackupFrequency,
        onManualBackupNow = callbacks.onManualBackupNow,
        onPickRestoreFile = callbacks.onPickRestoreFile,
        onLoadSampleData = callbacks.onLoadSampleData,
        onRequestResetConfirm = onRequestResetConfirm,
      )

    SettingsSubCategory.UPDATE ->
      UpdateSettingsPanel(
        uiState = uiState,
        onOpenRepoDialog = onOpenRepoDialog,
        onToggleAutoCheckUpdate = callbacks.onToggleAutoCheckUpdate,
        onCheckUpdatesNow = callbacks.onCheckUpdatesNow,
      )

    SettingsSubCategory.ABOUT ->
      AboutSettingsPanel(
        onRestartTutorial = callbacks.onRestartTutorial,
        onOpenChangelogDialog = onOpenChangelogDialog,
      )
  }
}

@Composable
fun SettingsChildDialogsHost(
  uiState: MotoLogUiState,
  callbacks: SettingsCallbacks,
  showServicePresets: Boolean,
  onDismissServicePresets: () -> Unit,
  showFuelPresets: Boolean,
  onDismissFuelPresets: () -> Unit,
  showRepoDialog: Boolean,
  onDismissRepoDialog: () -> Unit,
  showChangelogDialog: Boolean,
  onDismissChangelogDialog: () -> Unit,
  showResetConfirm: Boolean,
  onDismissResetConfirm: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  if (showServicePresets) {
    ServicePresetsManagerDialog(
      presets = uiState.servicePresets,
      onSavePreset = callbacks.onSaveServicePreset,
      onDeletePreset = callbacks.onDeleteServicePreset,
      onDismiss = onDismissServicePresets,
    )
  }

  if (showFuelPresets) {
    FuelPresetsManagerDialog(
      presets = uiState.fuelPresets,
      onSavePreset = callbacks.onSaveFuelPreset,
      onDeletePreset = callbacks.onDeleteFuelPreset,
      onDismiss = onDismissFuelPresets,
    )
  }

  if (showRepoDialog) {
    GitHubRepoConfigDialog(
      currentRepo = uiState.preferences.githubRepo,
      onSave = {
        callbacks.onSaveGithubRepo(it)
        onDismissRepoDialog()
      },
      onDismiss = onDismissRepoDialog,
    )
  }

  if (showChangelogDialog) {
    AppChangelogDialog(onDismiss = onDismissChangelogDialog)
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = onDismissResetConfirm,
      title = { Text("Reset Semua Catatan?") },
      text = {
        Text(
          "Semua kendaraan, riwayat servis, dan riwayat BBM di SQL lokal akan dihapus. Preset bawaan tetap tersedia."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            callbacks.onResetAllData()
            onDismissResetConfirm()
          }
        ) {
          Text("Hapus Semua", color = palette.dangerColor)
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissResetConfirm) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun GarageSettingsPanel(
  uiState: MotoLogUiState,
  onAddVehicle: () -> Unit,
  onEditVehicle: (VehicleEntity) -> Unit,
  onOpenServicePresets: () -> Unit,
  onOpenFuelPresets: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Column(modifier = Modifier.fillMaxWidth()) {
    SettingsActionRow(
      icon = Icons.Rounded.DirectionsCar,
      accentColor = palette.serviceAccent,
      title = "Kendaraan Terdaftar (${uiState.vehicles.size})",
      subtitle = "Tambah atau ubah data motor & mobil Anda",
      onClick = {
        val first = uiState.activeVehicle ?: uiState.vehicles.firstOrNull()
        if (first == null) onAddVehicle() else onEditVehicle(first)
      },
    )
    if (uiState.vehicles.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        uiState.vehicles.forEach { v ->
          FilterChip(
            selected = v.id == uiState.activeVehicle?.id,
            onClick = { onEditVehicle(v) },
            label = { Text("${v.name} (${v.type})") },
          )
        }
        FilterChip(
          selected = false,
          onClick = onAddVehicle,
          label = { Text("+ Tambah") },
        )
      }
    } else {
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedButton(
        onClick = onAddVehicle,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text("+ Tambah Kendaraan Pertama")
      }
    }

    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
    SettingsActionRow(
      icon = Icons.Rounded.Build,
      accentColor = palette.serviceAccent,
      title = "Preset Kategori Servis (${uiState.servicePresets.size})",
      subtitle = "Edit interval km & hari untuk Motor dan Mobil",
      onClick = onOpenServicePresets,
      modifier = Modifier.testTag("manage_service_presets_row"),
    )
    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
    SettingsActionRow(
      icon = Icons.Rounded.LocalGasStation,
      accentColor = palette.fuelAccent,
      title = "Preset Jenis BBM (${uiState.fuelPresets.size})",
      subtitle = "Atur merek BBM & harga default per liter",
      onClick = onOpenFuelPresets,
      modifier = Modifier.testTag("manage_fuel_presets_row"),
    )
  }
}

@Composable
private fun AppearanceSettingsPanel(
  uiState: MotoLogUiState,
  onSelectTheme: (ThemePreset) -> Unit,
  onSelectDashboardTemplate: (DashboardTemplate) -> Unit,
  onSelectFont: (AppFontOption) -> Unit,
  onChangeFontScale: (Float) -> Unit,
  onSelectAccentColorHex: (String) -> Unit,
  onSelectTextColorHex: (String) -> Unit,
  onResetVisual: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val prefs = uiState.preferences

  Column(modifier = Modifier.fillMaxWidth()) {
    Text("Template Tema", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ThemePreset.entries.forEach { preset ->
        FilterChip(
          selected = prefs.themePreset == preset,
          onClick = { onSelectTheme(preset) },
          label = { Text(preset.label) },
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text("Template Tampilan Dashboard", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      DashboardTemplate.entries.forEach { tpl ->
        FilterChip(
          selected = prefs.dashboardTemplate == tpl,
          onClick = { onSelectDashboardTemplate(tpl) },
          label = { Text(tpl.label) },
        )
      }
    }
    Text(
      text = prefs.dashboardTemplate.description,
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
      modifier = Modifier.padding(top = 4.dp),
    )

    Spacer(modifier = Modifier.height(12.dp))
    Text("Jenis Font", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AppFontOption.entries.forEach { fontOpt ->
        FilterChip(
          selected = prefs.fontOption == fontOpt,
          onClick = { onSelectFont(fontOpt) },
          label = {
            Text(
              text = fontOpt.label,
              fontFamily = fontFamilyFor(fontOpt),
            )
          },
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Ukuran Font", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
      Text("${(prefs.fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = palette.primary)
    }
    Slider(
      value = prefs.fontScale,
      onValueChange = onChangeFontScale,
      valueRange = 0.85f..1.25f,
      steps = 7,
    )

    Spacer(modifier = Modifier.height(8.dp))
    Text("Warna Aksen Utama", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    SwatchRow(
      swatches = AccentColorSwatches,
      selectedHex = prefs.customAccentColorHex,
      onSelectHex = onSelectAccentColorHex,
    )

    Spacer(modifier = Modifier.height(12.dp))
    Text("Warna Font / Teks", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    SwatchRow(
      swatches = TextColorSwatches,
      selectedHex = prefs.customTextColorHex,
      onSelectHex = onSelectTextColorHex,
    )

    Spacer(modifier = Modifier.height(14.dp))
    OutlinedButton(
      onClick = onResetVisual,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Reset Kustomisasi Tampilan")
    }
  }
}

@Composable
private fun BackupSettingsPanel(
  uiState: MotoLogUiState,
  onPickBackupFolder: () -> Unit,
  onToggleAutoBackupOnInput: (Boolean) -> Unit,
  onSelectBackupFrequency: (BackupFrequency) -> Unit,
  onManualBackupNow: () -> Unit,
  onPickRestoreFile: () -> Unit,
  onLoadSampleData: () -> Unit,
  onRequestResetConfirm: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val prefs = uiState.preferences

  Column(modifier = Modifier.fillMaxWidth()) {
    SettingsActionRow(
      icon = Icons.Rounded.FolderOpen,
      accentColor = palette.fuelAccent,
      title = if (prefs.backupFolderUri.isBlank()) "Pilih Folder Backup Lokal" else "Folder Backup Aktif",
      subtitle =
        if (prefs.backupFolderUri.isBlank()) "Belum dipilih — ketuk untuk menentukan folder"
        else "Terhubung • ${prefs.lastBackupStatus}",
      onClick = onPickBackupFolder,
      modifier = Modifier.testTag("pick_backup_folder_row"),
    )
    if (prefs.lastBackupTimeMillis > 0L) {
      Text(
        text = "Backup terakhir: ${Formatters.dateTimeShort(prefs.lastBackupTimeMillis)}",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textMuted,
        modifier = Modifier.padding(start = 36.dp, bottom = 6.dp),
      )
    }

    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Auto-Backup Saat Ada Input", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Text(
          "Otomatis simpan ke folder lokal setiap menambah/mengubah catatan",
          style = MaterialTheme.typography.bodySmall,
          color = palette.textMuted,
        )
      }
      Switch(checked = prefs.autoBackupOnInput, onCheckedChange = onToggleAutoBackupOnInput)
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text("Jadwal Backup Berkala", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackupFrequency.entries.forEach { freq ->
        FilterChip(
          selected = prefs.backupFrequency == freq,
          onClick = { onSelectBackupFrequency(freq) },
          label = { Text(freq.label) },
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = onManualBackupNow,
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Backup")
      }
      OutlinedButton(
        onClick = onPickRestoreFile,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Restore")
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(
        onClick = onLoadSampleData,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("load_sample_data_btn"),
      ) {
        Text("Muat Data Contoh")
      }
      TextButton(
        onClick = onRequestResetConfirm,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reset_all_data_btn"),
      ) {
        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = palette.dangerColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Hapus Semua", color = palette.dangerColor)
      }
    }
  }
}

@Composable
private fun UpdateSettingsPanel(
  uiState: MotoLogUiState,
  onOpenRepoDialog: () -> Unit,
  onToggleAutoCheckUpdate: (Boolean) -> Unit,
  onCheckUpdatesNow: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val prefs = uiState.preferences

  Column(modifier = Modifier.fillMaxWidth()) {
    SettingsActionRow(
      icon = Icons.Rounded.SystemUpdate,
      accentColor = palette.secondary,
      title = "Repositori GitHub",
      subtitle =
        if (prefs.githubRepo.isBlank()) "Belum diisi (ketuk untuk mengisi owner/repo)"
        else prefs.githubRepo,
      onClick = onOpenRepoDialog,
      modifier = Modifier.testTag("github_repo_config_row"),
    )
    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Cek Otomatis Saat Dibuka", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Text("Berjalan otomatis bila repositori GitHub sudah diisi", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
      }
      Switch(checked = prefs.autoCheckUpdateOnLaunch, onCheckedChange = onToggleAutoCheckUpdate)
    }
    Spacer(modifier = Modifier.height(14.dp))
    Button(
      onClick = onCheckUpdatesNow,
      colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("check_github_update_btn"),
    ) {
      Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Cek Pembaruan Sekarang")
    }
  }
}

@Composable
private fun AboutSettingsPanel(
  onRestartTutorial: () -> Unit,
  onOpenChangelogDialog: () -> Unit,
) {
  val palette = LocalMotoPalette.current

  Column(modifier = Modifier.fillMaxWidth()) {
    SettingsActionRow(
      icon = Icons.AutoMirrored.Rounded.HelpOutline,
      accentColor = palette.safeColor,
      title = "Tutorial Interaktif",
      subtitle = "Sorot dan pelajari tiap fungsi utama di Dashboard",
      onClick = onRestartTutorial,
      modifier = Modifier.testTag("restart_tutorial_row"),
    )
    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
    SettingsActionRow(
      icon = Icons.Rounded.Info,
      accentColor = palette.primary,
      title = "MotoLog v${BuildConfig.VERSION_NAME}",
      subtitle = "Lihat Changelog & What's New versi terpasang",
      onClick = onOpenChangelogDialog,
    )
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  accentColor: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalMotoPalette.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(vertical = 8.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = CircleShape,
      color = accentColor.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
      modifier = Modifier.size(36.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = palette.textMuted,
    )
  }
}

@Composable
private fun SwatchRow(
  swatches: List<com.example.ui.theme.ColorSwatchOption>,
  selectedHex: String,
  onSelectHex: (String) -> Unit,
) {
  val palette = LocalMotoPalette.current
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    swatches.forEach { swatch ->
      val selected = selectedHex.equals(swatch.hex, ignoreCase = true)
      if (swatch.hex.isBlank()) {
        FilterChip(
          selected = selected,
          onClick = { onSelectHex("") },
          label = { Text(swatch.name) },
        )
      } else {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(swatch.color)
              .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) palette.primary else palette.border,
                shape = CircleShape,
              )
              .clickable { onSelectHex(swatch.hex) }
        )
      }
    }
  }
}
