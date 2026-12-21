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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.FuelPresetEntity
import com.example.data.local.ServicePresetEntity
import com.example.ui.components.FloatingModalPortal
import com.example.ui.components.FloatingModalSurface
import com.example.ui.theme.AccentColorSwatches
import com.example.ui.theme.LocalIsVintageChrome
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.MotoFormTextField
import com.example.ui.theme.VintageColors
import com.example.ui.theme.VintageWalnutPalette
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.retroFilterChipBorder
import com.example.ui.theme.retroFilterChipColors
import com.example.ui.theme.retroOutlinedButtonBorder
import com.example.ui.theme.retroOutlinedButtonColors
import com.example.ui.util.Formatters

@Composable
fun ServicePresetsManagerDialog(
  presets: List<ServicePresetEntity>,
  onSavePreset: (ServicePresetEntity) -> Unit,
  onDeletePreset: (ServicePresetEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = if (isVintage) VintageWalnutPalette else LocalMotoPalette.current
  var editingPreset by remember { mutableStateOf<ServicePresetEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  ImeSafeFullDialog(
    title = "Preset Kategori Servis",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Tutup")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          editingPreset = null
          showEditor = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Preset Baru", fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Text(
      text = "Sesuaikan kategori perawatan beserta interval km dan hari default.",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
    )
    Spacer(modifier = Modifier.height(10.dp))

    val cardBg = if (isVintage) VintageColors.CreamDial else palette.surfaceVariant
    val cardBorder =
      if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.85f) else palette.border
    val cardText = if (isVintage) VintageColors.DialInk else palette.textPrimary
    val cardMuted = if (isVintage) VintageColors.DialRingInk else palette.textMuted
    val cardEditTint = if (isVintage) VintageColors.WalnutMid else palette.primary
    val cardDeleteTint = if (isVintage) VintageColors.VintageRed else palette.dangerColor

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      presets.forEach { preset ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cardBg,
          border = BorderStroke(if (isVintage) 1.2.dp else 1.dp, cardBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(preset.name, style = MaterialTheme.typography.titleSmall, color = cardText, fontWeight = FontWeight.Bold)
              Text(
                text = "${preset.targetType} • ${Formatters.km(preset.intervalKm)} / ${preset.intervalDays} hari",
                style = MaterialTheme.typography.labelSmall,
                color = cardMuted,
              )
            }
            Row {
              IconButton(
                onClick = {
                  editingPreset = preset
                  showEditor = true
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit Preset", tint = cardEditTint, modifier = Modifier.size(18.dp))
              }
              IconButton(
                onClick = { onDeletePreset(preset) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Preset", tint = cardDeleteTint, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }

  if (showEditor) {
    ServicePresetEditorDialog(
      initial = editingPreset,
      onDismiss = { showEditor = false },
      onSave = {
        onSavePreset(it)
        showEditor = false
      },
    )
  }
}

@Composable
private fun ServicePresetEditorDialog(
  initial: ServicePresetEntity?,
  onDismiss: () -> Unit,
  onSave: (ServicePresetEntity) -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = if (isVintage) VintageWalnutPalette else LocalMotoPalette.current
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var targetType by remember { mutableStateOf(initial?.targetType ?: "ALL") }
  var intervalKmText by remember { mutableStateOf((initial?.intervalKm ?: 3000).toString()) }
  var intervalDaysText by remember { mutableStateOf((initial?.intervalDays ?: 90).toString()) }

  ImeSafeFullDialog(
    title = if (initial == null) "Tambah Preset Servis" else "Ubah Preset Servis",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          if (name.isNotBlank()) {
            closeThen {
              onSave(
                ServicePresetEntity(
                  id = initial?.id ?: 0L,
                  name = name.trim(),
                  targetType = targetType,
                  intervalKm = (intervalKmText.toIntOrNull() ?: 3000).coerceAtLeast(100),
                  intervalDays = (intervalDaysText.toIntOrNull() ?: 90).coerceAtLeast(7),
                  iconKey = initial?.iconKey ?: "wrench",
                  isCustom = true,
                )
              )
            }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Text("Simpan Preset", fontWeight = FontWeight.Bold)
      }
    },
  ) {
    MotoFormTextField(
      value = name,
      onValueChange = { name = it },
      label = "Nama Kategori Servis *",
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text("Berlaku Untuk", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("ALL" to "Semua", "MOTOR" to "Motor", "MOBIL" to "Mobil").forEach { (key, label) ->
        val selected = targetType == key
        FilterChip(
          selected = selected,
          onClick = { targetType = key },
          label = { Text(label) },
          colors = retroFilterChipColors(accentColor = palette.primary),
          border = retroFilterChipBorder(selected = selected, accentColor = palette.primary),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MotoFormTextField(
        value = intervalKmText,
        onValueChange = { intervalKmText = it.filter(Char::isDigit) },
        label = "Interval km",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      MotoFormTextField(
        value = intervalDaysText,
        onValueChange = { intervalDaysText = it.filter(Char::isDigit) },
        label = "Interval Hari",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
fun FuelPresetsManagerDialog(
  presets: List<FuelPresetEntity>,
  onSavePreset: (FuelPresetEntity) -> Unit,
  onDeletePreset: (FuelPresetEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = if (isVintage) VintageWalnutPalette else LocalMotoPalette.current
  var editingPreset by remember { mutableStateOf<FuelPresetEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  ImeSafeFullDialog(
    title = "Preset Jenis BBM",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Tutup")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          editingPreset = null
          showEditor = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = palette.fuelAccent, contentColor = palette.onSecondary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("BBM Baru", fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Text(
      text = "Kelola jenis BBM dan harga default per liter.",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
    )
    Spacer(modifier = Modifier.height(10.dp))

    val cardBg = if (isVintage) VintageColors.CreamDial else palette.surfaceVariant
    val cardBorder =
      if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.85f) else palette.border
    val cardText = if (isVintage) VintageColors.DialInk else palette.textPrimary
    val cardMuted = if (isVintage) VintageColors.DialRingInk else palette.textMuted
    val cardEditTint = if (isVintage) VintageColors.WalnutMid else palette.fuelAccent
    val cardDeleteTint = if (isVintage) VintageColors.VintageRed else palette.dangerColor

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      presets.forEach { preset ->
        val badgeColor = parseHexColorOrNull(preset.badgeColorHex) ?: palette.fuelAccent
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cardBg,
          border = BorderStroke(if (isVintage) 1.2.dp else 1.dp, cardBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(badgeColor))
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(preset.name, style = MaterialTheme.typography.titleSmall, color = cardText, fontWeight = FontWeight.Bold)
                Text(
                  text = "${preset.targetType} • ${Formatters.rupiah(preset.defaultPricePerLiter)}/L",
                  style = MaterialTheme.typography.labelSmall,
                  color = cardMuted,
                )
              }
            }
            Row {
              IconButton(
                onClick = {
                  editingPreset = preset
                  showEditor = true
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit BBM", tint = cardEditTint, modifier = Modifier.size(18.dp))
              }
              IconButton(
                onClick = { onDeletePreset(preset) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus BBM", tint = cardDeleteTint, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }

  if (showEditor) {
    FuelPresetEditorDialog(
      initial = editingPreset,
      onDismiss = { showEditor = false },
      onSave = {
        onSavePreset(it)
        showEditor = false
      },
    )
  }
}

@Composable
private fun FuelPresetEditorDialog(
  initial: FuelPresetEntity?,
  onDismiss: () -> Unit,
  onSave: (FuelPresetEntity) -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = if (isVintage) VintageWalnutPalette else LocalMotoPalette.current
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var targetType by remember { mutableStateOf(initial?.targetType ?: "ALL") }
  var priceText by remember { mutableStateOf((initial?.defaultPricePerLiter ?: 10000.0).toLong().toString()) }
  var badgeHex by remember { mutableStateOf(initial?.badgeColorHex ?: "#3B82F6") }

  ImeSafeFullDialog(
    title = if (initial == null) "Tambah Preset BBM" else "Ubah Preset BBM",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = {
          if (name.isNotBlank()) {
            closeThen {
              onSave(
                FuelPresetEntity(
                  id = initial?.id ?: 0L,
                  name = name.trim(),
                  targetType = targetType,
                  defaultPricePerLiter = priceText.toDoubleOrNull() ?: 10000.0,
                  badgeColorHex = badgeHex,
                  isCustom = true,
                )
              )
            }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = palette.fuelAccent, contentColor = palette.onSecondary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Text("Simpan BBM", fontWeight = FontWeight.Bold)
      }
    },
  ) {
    MotoFormTextField(
      value = name,
      onValueChange = { name = it },
      label = "Nama BBM *",
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(10.dp))
    MotoFormTextField(
      value = priceText,
      onValueChange = { priceText = it.filter(Char::isDigit) },
      label = "Harga Default / Liter (Rp)",
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text("Berlaku Untuk", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("ALL" to "Semua", "MOTOR" to "Motor", "MOBIL" to "Mobil").forEach { (key, label) ->
        val selected = targetType == key
        FilterChip(
          selected = selected,
          onClick = { targetType = key },
          label = { Text(label) },
          colors = retroFilterChipColors(accentColor = palette.fuelAccent),
          border = retroFilterChipBorder(selected = selected, accentColor = palette.fuelAccent),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AccentColorSwatches.filter { it.hex.isNotBlank() }.forEach { swatch ->
        val selected = badgeHex.equals(swatch.hex, ignoreCase = true)
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(34.dp)
              .clip(CircleShape)
              .background(swatch.color)
              .border(
                if (selected) 3.dp else 1.2.dp,
                if (selected) {
                  if (isVintage) VintageColors.IvoryText else palette.textPrimary
                } else {
                  if (isVintage) VintageColors.ChromeMid.copy(alpha = 0.7f) else palette.border
                },
                CircleShape,
              )
              .clickable { badgeHex = swatch.hex }
        )
      }
    }
  }
}

@Composable
fun GitHubRepoConfigDialog(
  currentRepo: String,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val isVintage = LocalIsVintageChrome.current
  val palette = if (isVintage) VintageWalnutPalette else LocalMotoPalette.current
  var repoInput by remember { mutableStateOf(currentRepo) }

  ImeSafeFullDialog(
    title = "Repositori GitHub Auto-Update",
    onDismiss = onDismiss,
    bottomActions = { closeThen ->
      OutlinedButton(
        onClick = { closeThen(onDismiss) },
        colors = retroOutlinedButtonColors(),
        border = retroOutlinedButtonBorder(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Batal")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Button(
        onClick = { closeThen { onSave(repoInput) } },
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize(),
      ) {
        Text("Simpan Repo", fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Text(
      text = "Masukkan format owner/repo atau URL GitHub publik tempat file APK rilis diunggah.",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
    )
    Spacer(modifier = Modifier.height(10.dp))
    MotoFormTextField(
      value = repoInput,
      onValueChange = { repoInput = it },
      label = "Repositori GitHub",
      placeholder = "contoh: ekofebri/motolog",
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
fun AppChangelogDialog(onDismiss: () -> Unit) {
  FloatingModalPortal(onDismissRequest = onDismiss) { closeThen ->
    FloatingModalSurface {
      val palette = LocalMotoPalette.current
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text(
          text = "MotoLog v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.titleLarge,
          color = palette.textPrimary,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.border)
        Spacer(modifier = Modifier.height(10.dp))
        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text("What's New (v1.4):", style = MaterialTheme.typography.titleSmall, color = palette.primary)
          Text("• Widget \"MotoLog • Dial Retro\": nama kendaraan melingkar penuh di cincin kayu walnut atas & pelat nomor melingkar tegak di bagian bawah", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
          Text("• Drum odometer mekanis 6 digit diperbesar agar terbaca jelas dari layar utama", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
          Text("• Tombol cepat + BBM dan + Servis diperbesar di kedua widget agar lebih nyaman disentuh", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
          Text("• Header nama kendaraan di widget \"MotoLog Status\" kini mendukung hingga 2 baris agar tidak terpotong", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)

          Spacer(modifier = Modifier.height(8.dp))
          Text("Riwayat v1.3:", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
          Text("• Widget baru \"MotoLog • Dial Retro\" berbentuk lingkaran speedometer klasik (bezel krom, cincin kayu walnut, dial krem & drum odometer mekanis)", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Panel mengambang cepat semi-transparan 80% saat menekan + BBM / + Servis di kedua widget tanpa membuka aplikasi penuh", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Panel mengambang otomatis mengikuti tema aktif aplikasi (termasuk Klasik Retro) dan langsung menyinkronkan kedua widget", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)

          Spacer(modifier = Modifier.height(8.dp))
          Text("Riwayat v1.2:", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
          Text("• Tema Klasik Retro kini menyatu penuh ke seluruh form edit, pengelola preset, dan pemilih tanggal (panel kayu walnut, bezel krom, & dial krem)", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Perbaikan kontras dua lapis pada seluruh dialog melayang saat template Klasik Retro aktif", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Peningkatan widget ukuran kecil/meninggi (2×2 & 2×3) serta tombol ganti kendaraan mandiri langsung di widget", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)

          Spacer(modifier = Modifier.height(8.dp))
          Text("Riwayat v1.1:", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
          Text("• Widget Home Screen \"Asymmetric Floating Elements\" transparan dengan ilustrasi vektor 3/4 Motor & Mobil", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Widget responsif (2×1, 4×2, 4×3+), Material 3 Dynamic Color, ganti cepat kendaraan & sinkron otomatis", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Tombol kapsul melayang + BBM & + Servis langsung membuka form input dari Home Screen", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Menu Pengaturan kipas radial dengan panel kertas lipat 3D & dukungan restore backup JSON versi lama", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Perbaikan posisi kartu Tutorial Interaktif agar tidak lagi tumpang tindih dengan grafik & navigasi bawah", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)

          Spacer(modifier = Modifier.height(8.dp))
          Text("Riwayat v1.0:", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
          Text("• Pencatatan servis & BBM multi-kendaraan berbasis SQL lokal", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Estimasi servis berikutnya kombinasi odometer (km) & interval hari", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Grafik pengeluaran bulanan interaktif Servis vs BBM", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
          Text("• Auto-backup lokal (SAF) & auto-update GitHub in-app dengan auto-cleanup APK", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = { closeThen(onDismiss) },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          Text("Tutup")
        }
      }
    }
  }
}
